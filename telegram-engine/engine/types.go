package engine

// EventType enumerates structured events emitted from Go to Kotlin via JNI callback.
type EventType string

const (
	EventNewMessage               EventType = "NewMessage"
	EventNewChannelPost           EventType = "NewChannelPost"
	EventMessageEdited            EventType = "MessageEdited"
	EventMessageDeleted           EventType = "MessageDeleted"
	EventChatUpdated              EventType = "ChatUpdated"
	EventChannelUpdated           EventType = "ChannelUpdated"
	EventUserStatusChanged        EventType = "UserStatusChanged"
	EventUploadProgress           EventType = "UploadProgress"
	EventDownloadProgress         EventType = "DownloadProgress"
	EventConnectionStateChanged   EventType = "ConnectionStateChanged"
	EventAuthenticationState      EventType = "AuthenticationStateChanged"
	EventSynchronizationCompleted EventType = "SynchronizationCompleted"
	EventErrorOccurred            EventType = "ErrorOccurred"
)

type EngineEvent struct {
	Type    EventType `json:"type"`
	Payload any       `json:"payload"`
	TimeMs  int64     `json:"timeMs"`
}

type AuthState string

const (
	AuthUninitialized   AuthState = "UNINITIALIZED"
	AuthWaitPhoneNumber AuthState = "WAIT_PHONE_NUMBER"
	AuthWaitCode        AuthState = "WAIT_CODE"
	AuthWaitPassword    AuthState = "WAIT_PASSWORD"
	AuthWaitQRScan      AuthState = "WAIT_QR_SCAN"
	AuthAuthorized      AuthState = "AUTHORIZED"
	AuthLoggedOut       AuthState = "LOGGED_OUT"
)

type Config struct {
	APIID            int    `json:"apiId"`
	APIHash          string `json:"apiHash"`
	DeviceModel      string `json:"deviceModel"`
	SystemVersion    string `json:"systemVersion"`
	AppVersion       string `json:"appVersion"`
	SystemLangCode   string `json:"systemLangCode"`
	LangCode         string `json:"langCode"`
	SessionFilePath  string `json:"sessionFilePath"`
	MediaCacheDir    string `json:"mediaCacheDir"`
}

type FeedPostDTO struct {
	ChannelID         int64  `json:"channelId"`
	ChannelAccessHash int64  `json:"channelAccessHash"`
	ChannelTitle      string `json:"channelTitle"`
	ChannelUsername   string `json:"channelUsername"`
	IsVerified        bool   `json:"isVerified"`
	MessageID         int    `json:"messageId"`
	Text              string `json:"text"`
	EntitiesJSON      string `json:"entitiesJson"`
	DateEpochSec      int64  `json:"dateEpochSec"`
	EditDateEpochSec  int64  `json:"editDateEpochSec"`
	Views             int    `json:"views"`
	Forwards          int    `json:"forwards"`
	RepliesCount      int    `json:"repliesCount"`
	GroupedID         int64  `json:"groupedId"`
	MediaType         string `json:"mediaType"`
	MediaRef          string `json:"mediaRef"`
	ForwardedFrom     string `json:"forwardedFrom"`
	ReactionsJSON     string `json:"reactionsJson"`
	PollJSON          string `json:"pollJson"`
	PostLink          string `json:"postLink"`
}

type DialogDTO struct {
	PeerID         int64  `json:"peerId"`
	PeerType       string `json:"peerType"` // user | chat | channel
	AccessHash     int64  `json:"accessHash"`
	Title          string `json:"title"`
	Username       string `json:"username"`
	LastMessage    string `json:"lastMessage"`
	LastDateSec    int64  `json:"lastDateSec"`
	UnreadCount    int    `json:"unreadCount"`
	IsPinned       bool   `json:"isPinned"`
	IsMuted        bool   `json:"isMuted"`
	IsArchived     bool   `json:"isArchived"`
	IsVerified     bool   `json:"isVerified"`
	IsBroadcast    bool   `json:"isBroadcast"`
	IsOnline       bool   `json:"isOnline"`
	DraftText      string `json:"draftText"`
	FolderID       int    `json:"folderId"`
}

type EngineResult struct {
	OK    bool   `json:"ok"`
	Data  any    `json:"data,omitempty"`
	Error string `json:"error,omitempty"`
}
