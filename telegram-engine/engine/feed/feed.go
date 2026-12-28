package feed

import (
	"context"
	"fmt"
	"sort"

	"github.com/gotd/td/tg"
	"github.com/tygram/telegram-engine/engine"
)

// Service builds Tygram's chronological channel-only feed using Telegram MTProto APIs.
// Non-negotiable invariant: ONLY broadcast channels (c.Broadcast == true) are queried.
// Private user chats and ordinary groups/supergroups are strictly excluded.
type Service struct {
	api *tg.Client
}

func NewService(api *tg.Client) *Service {
	return &Service{api: api}
}

// GetJoinedChannels fetches all broadcast channels the authenticated user has joined.
func (s *Service) GetJoinedChannels(ctx context.Context) ([]*tg.Channel, error) {
	dialogs, err := s.api.MessagesGetDialogs(ctx, &tg.MessagesGetDialogsRequest{
		OffsetPeer: &tg.InputPeerEmpty{},
		Limit:      100,
	})
	if err != nil {
		return nil, fmt.Errorf("get dialogs: %w", err)
	}

	var chats []tg.ChatClass
	switch d := dialogs.(type) {
	case *tg.MessagesDialogs:
		chats = d.Chats
	case *tg.MessagesDialogsSlice:
		chats = d.Chats
	}

	channels := make([]*tg.Channel, 0)
	for _, c := range chats {
		ch, ok := c.(*tg.Channel)
		if !ok || !ch.Broadcast || ch.Left {
			continue
		}
		channels = append(channels, ch)
	}
	return channels, nil
}

// GetChannelPosts pulls paginated broadcast posts for a single channel.
func (s *Service) GetChannelPosts(
	ctx context.Context,
	ch *tg.Channel,
	offsetID int,
	limit int,
) ([]engine.FeedPostDTO, error) {
	peer := &tg.InputPeerChannel{
		ChannelID:  ch.ID,
		AccessHash: ch.AccessHash,
	}
	res, err := s.api.MessagesGetHistory(ctx, &tg.MessagesGetHistoryRequest{
		Peer:     peer,
		OffsetID: offsetID,
		Limit:    limit,
	})
	if err != nil {
		return nil, fmt.Errorf("channel %d history: %w", ch.ID, err)
	}

	var msgs []tg.MessageClass
	switch m := res.(type) {
	case *tg.MessagesChannelMessages:
		msgs = m.Messages
	case *tg.MessagesMessages:
		msgs = m.Messages
	case *tg.MessagesMessagesSlice:
		msgs = m.Messages
	}

	posts := make([]engine.FeedPostDTO, 0, len(msgs))
	for _, mc := range msgs {
		msg, ok := mc.(*tg.Message)
		if !ok {
			continue
		}
		mediaType := "none"
		switch msg.Media.(type) {
		case *tg.MessageMediaPhoto:
			mediaType = "photo"
		case *tg.MessageMediaDocument:
			mediaType = "document"
		case *tg.MessageMediaWebPage:
			mediaType = "link"
		case *tg.MessageMediaPoll:
			mediaType = "poll"
		}
		link := ""
		if ch.Username != "" {
			link = fmt.Sprintf("https://t.me/%s/%d", ch.Username, msg.ID)
		}
		views, _ := msg.GetViews()
		forwards, _ := msg.GetForwards()
		var repliesCount int
		if r, ok := msg.GetReplies(); ok {
			repliesCount = r.Replies
		}
		groupedID, _ := msg.GetGroupedID()
		editDate, _ := msg.GetEditDate()

		posts = append(posts, engine.FeedPostDTO{
			ChannelID:         ch.ID,
			ChannelAccessHash: ch.AccessHash,
			ChannelTitle:      ch.Title,
			ChannelUsername:   ch.Username,
			IsVerified:        ch.Verified,
			MessageID:         msg.ID,
			Text:              msg.Message,
			DateEpochSec:      int64(msg.Date),
			EditDateEpochSec:  int64(editDate),
			Views:             views,
			Forwards:          forwards,
			RepliesCount:      repliesCount,
			GroupedID:         groupedID,
			MediaType:         mediaType,
			PostLink:          link,
		})
	}
	return posts, nil
}

// GetFeedPosts merges recent posts across joined broadcast channels in reverse chronological order.
func (s *Service) GetFeedPosts(ctx context.Context, limitPerChannel int) ([]engine.FeedPostDTO, error) {
	channels, err := s.GetJoinedChannels(ctx)
	if err != nil {
		return nil, err
	}
	var all []engine.FeedPostDTO
	for _, ch := range channels {
		posts, err := s.GetChannelPosts(ctx, ch, 0, limitPerChannel)
		if err != nil {
			continue
		}
		all = append(all, posts...)
	}
	sort.Slice(all, func(i, j int) bool {
		if all[i].DateEpochSec == all[j].DateEpochSec {
			return all[i].MessageID > all[j].MessageID
		}
		return all[i].DateEpochSec > all[j].DateEpochSec
	})
	return all, nil
}
