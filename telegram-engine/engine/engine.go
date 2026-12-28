package engine

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"sync"
	"time"

	"github.com/gotd/td/telegram"
	"github.com/gotd/td/telegram/auth"
	"github.com/gotd/td/tg"
	"github.com/tygram/telegram-engine/engine/session"
)

type EventSink func(eventJSON string)

// Engine wraps a single gotd/td MTProto 2.0 client lifecycle for Tygram.
// Never log verification codes, two-step passwords, session bytes, or auth keys.
type Engine struct {
	mu           sync.RWMutex
	cfg          Config
	storage      *session.FileStorage
	client       *telegram.Client
	dispatcher   tg.UpdateDispatcher
	cancel       context.CancelFunc
	authState    AuthState
	sink         EventSink
	pendingPhone string
	pendingHash  string
}

func NewEngine(sink EventSink) *Engine {
	return &Engine{
		authState:  AuthUninitialized,
		dispatcher: tg.NewUpdateDispatcher(),
		sink:       sink,
	}
}

func (e *Engine) emit(t EventType, payload any) {
	if e.sink == nil {
		return
	}
	b, err := json.Marshal(EngineEvent{
		Type:    t,
		Payload: payload,
		TimeMs:  time.Now().UnixMilli(),
	})
	if err == nil {
		e.sink(string(b))
	}
}

func (e *Engine) Initialize(cfg Config) error {
	e.mu.Lock()
	defer e.mu.Unlock()

	if cfg.APIID <= 0 || cfg.APIHash == "" {
		return errors.New("valid TELEGRAM_API_ID and TELEGRAM_API_HASH are required")
	}
	e.cfg = cfg
	e.storage = session.NewFileStorage(cfg.SessionFilePath)

	e.dispatcher.OnNewChannelMessage(func(ctx context.Context, entities tg.Entities, update *tg.UpdateNewChannelMessage) error {
		msg, ok := update.Message.(*tg.Message)
		if !ok {
			return nil
		}
		e.emit(EventNewChannelPost, map[string]any{
			"messageId": msg.ID,
			"date":      msg.Date,
		})
		return nil
	})
	e.dispatcher.OnNewMessage(func(ctx context.Context, entities tg.Entities, update *tg.UpdateNewMessage) error {
		msg, ok := update.Message.(*tg.Message)
		if !ok {
			return nil
		}
		e.emit(EventNewMessage, map[string]any{
			"messageId": msg.ID,
			"date":      msg.Date,
		})
		return nil
	})

	e.client = telegram.NewClient(cfg.APIID, cfg.APIHash, telegram.Options{
		SessionStorage: e.storage,
		UpdateHandler:  e.dispatcher,
		Device: telegram.DeviceConfig{
			DeviceModel:    cfg.DeviceModel,
			SystemVersion:  cfg.SystemVersion,
			AppVersion:     cfg.AppVersion,
			SystemLangCode: cfg.SystemLangCode,
			LangCode:       cfg.LangCode,
		},
	})

	ctx, cancel := context.WithCancel(context.Background())
	e.cancel = cancel
	go e.runClient(ctx)

	return nil
}

func (e *Engine) runClient(ctx context.Context) {
	e.emit(EventConnectionStateChanged, map[string]string{"state": "connecting"})
	err := e.client.Run(ctx, func(runCtx context.Context) error {
		e.emit(EventConnectionStateChanged, map[string]string{"state": "connected"})
		status, err := e.client.Auth().Status(runCtx)
		if err != nil {
			return err
		}
		if status.Authorized {
			e.setAuthState(AuthAuthorized)
		} else {
			e.setAuthState(AuthWaitPhoneNumber)
		}
		<-runCtx.Done()
		return runCtx.Err()
	})
	if err != nil && !errors.Is(err, context.Canceled) {
		e.emit(EventErrorOccurred, map[string]string{"error": err.Error()})
	}
	e.emit(EventConnectionStateChanged, map[string]string{"state": "disconnected"})
}

func (e *Engine) setAuthState(state AuthState) {
	e.mu.Lock()
	e.authState = state
	e.mu.Unlock()
	e.emit(EventAuthenticationState, map[string]string{"state": string(state)})
}

func (e *Engine) RequestLoginCode(ctx context.Context, phone string) error {
	e.mu.RLock()
	client := e.client
	e.mu.RUnlock()
	if client == nil {
		return errors.New("engine not initialized")
	}
	sent, err := client.Auth().SendCode(ctx, phone, auth.SendCodeOptions{})
	if err != nil {
		return fmt.Errorf("send code: %w", err)
	}
	code, ok := sent.(*tg.AuthSentCode)
	if !ok {
		return errors.New("unexpected send code response")
	}
	e.mu.Lock()
	e.pendingPhone = phone
	e.pendingHash = code.PhoneCodeHash
	e.mu.Unlock()
	e.setAuthState(AuthWaitCode)
	return nil
}

func (e *Engine) VerifyLoginCode(ctx context.Context, code string) error {
	e.mu.RLock()
	client, phone, hash := e.client, e.pendingPhone, e.pendingHash
	e.mu.RUnlock()
	if client == nil {
		return errors.New("engine not initialized")
	}
	_, err := client.Auth().SignIn(ctx, phone, code, hash)
	if errors.Is(err, auth.ErrPasswordAuthNeeded) {
		e.setAuthState(AuthWaitPassword)
		return err
	}
	if err != nil {
		return err
	}
	e.setAuthState(AuthAuthorized)
	return nil
}

func (e *Engine) VerifyTwoStepPassword(ctx context.Context, password string) error {
	e.mu.RLock()
	client := e.client
	e.mu.RUnlock()
	if client == nil {
		return errors.New("engine not initialized")
	}
	if _, err := client.Auth().Password(ctx, password); err != nil {
		return err
	}
	e.setAuthState(AuthAuthorized)
	return nil
}

func (e *Engine) Logout(ctx context.Context) error {
	e.mu.RLock()
	client := e.client
	storage := e.storage
	e.mu.RUnlock()
	if client != nil {
		_, _ = client.API().AuthLogOut(ctx)
	}
	if storage != nil {
		_ = storage.Clear()
	}
	e.setAuthState(AuthLoggedOut)
	return nil
}

func (e *Engine) Close() {
	e.mu.Lock()
	cancel := e.cancel
	e.cancel = nil
	e.mu.Unlock()
	if cancel != nil {
		cancel()
	}
}
