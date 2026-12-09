package de.connect2x.trixnity.messenger.compose.view

import de.connect2x.messenger.compose.view.room.timeline.element.message.AudioRoomMessageTimelineElementView
import de.connect2x.messenger.compose.view.room.timeline.element.message.AudioRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.core.serialization.events.EventContentSerializerMappings
import de.connect2x.trixnity.core.serialization.events.default
import de.connect2x.trixnity.messenger.FontKind
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.compose.view.common.FilePickerTypeSelectionView
import de.connect2x.trixnity.messenger.compose.view.common.FilePickerTypeSelectionViewImpl
import de.connect2x.trixnity.messenger.compose.view.common.MatrixUsernameView
import de.connect2x.trixnity.messenger.compose.view.common.MatrixUsernameViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.AddMatrixAccountView
import de.connect2x.trixnity.messenger.compose.view.connecting.AddMatrixAccountViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.AdditionalConnectingWizardStep
import de.connect2x.trixnity.messenger.compose.view.connecting.AdditionalConnectingWizardStepImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.MatrixClientInitializationFailureView
import de.connect2x.trixnity.messenger.compose.view.connecting.MatrixClientInitializationFailureViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.MatrixClientInitializationView
import de.connect2x.trixnity.messenger.compose.view.connecting.MatrixClientInitializationViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.OAuth2AuthorizationCodeLoginView
import de.connect2x.trixnity.messenger.compose.view.connecting.OAuth2AuthorizationCodeLoginViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.OAuth2DeviceAuthorizationLoginView
import de.connect2x.trixnity.messenger.compose.view.connecting.OAuth2DeviceAuthorizationLoginViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.PasswordLoginView
import de.connect2x.trixnity.messenger.compose.view.connecting.PasswordLoginViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.RegisterNewAccountView
import de.connect2x.trixnity.messenger.compose.view.connecting.RegisterNewAccountViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.RemoveMatrixAccountView
import de.connect2x.trixnity.messenger.compose.view.connecting.RemoveMatrixAccountViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.SSOLoginView
import de.connect2x.trixnity.messenger.compose.view.connecting.SSOLoginViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.ServerDiscoveryStateView
import de.connect2x.trixnity.messenger.compose.view.connecting.ServerDiscoveryStateViewImpl
import de.connect2x.trixnity.messenger.compose.view.connecting.ServerInputFieldView
import de.connect2x.trixnity.messenger.compose.view.connecting.ServerInputFieldViewImpl
import de.connect2x.trixnity.messenger.compose.view.i18n.i18nViewModule
import de.connect2x.trixnity.messenger.compose.view.media.AudioPlayerView
import de.connect2x.trixnity.messenger.compose.view.media.AudioPlayerViewImpl
import de.connect2x.trixnity.messenger.compose.view.profiles.ProfileCreationView
import de.connect2x.trixnity.messenger.compose.view.profiles.ProfileCreationViewImpl
import de.connect2x.trixnity.messenger.compose.view.profiles.ProfileSelectionView
import de.connect2x.trixnity.messenger.compose.view.profiles.ProfileSelectionViewImpl
import de.connect2x.trixnity.messenger.compose.view.profiles.ProfilesView
import de.connect2x.trixnity.messenger.compose.view.profiles.ProfilesViewImpl
import de.connect2x.trixnity.messenger.compose.view.profiles.WithProfileSelectionView
import de.connect2x.trixnity.messenger.compose.view.profiles.WithProfileSelectionViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.JoinRoomActionView
import de.connect2x.trixnity.messenger.compose.view.room.JoinRoomActionViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.RoomView
import de.connect2x.trixnity.messenger.compose.view.room.RoomViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.ChangePowerLevelView
import de.connect2x.trixnity.messenger.compose.view.room.settings.ChangePowerLevelViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.ChangeRoomAvatarView
import de.connect2x.trixnity.messenger.compose.view.room.settings.ChangeRoomAvatarViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.ExportRoomView
import de.connect2x.trixnity.messenger.compose.view.room.settings.ExportRoomViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomDevInfoView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomDevInfoViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsExportRoomView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsExportRoomViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsHistoryVisibilityView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsHistoryVisibilityViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsJoinRulesView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsJoinRulesViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsLeaveRoomView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsLeaveRoomViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsMemberListElementView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsMemberListElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsMemberListView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsMemberListViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsNameView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsNameViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsNotificationsView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsNotificationsViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsPowerlevelView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsPowerlevelViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsPowerlevelViewImplEmpty
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsSecurityView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsSecurityViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsTopicView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsTopicViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsView
import de.connect2x.trixnity.messenger.compose.view.room.settings.RoomSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.SearchUsersSettingsView
import de.connect2x.trixnity.messenger.compose.view.room.settings.SearchUsersSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.TimelineElementDevInfoView
import de.connect2x.trixnity.messenger.compose.view.room.settings.TimelineElementDevInfoViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.UserProfileView
import de.connect2x.trixnity.messenger.compose.view.room.settings.UserProfileViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.addmembers.AddMembersToRoomNewSearchViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.settings.addmembers.AddMembersToRoomView
import de.connect2x.trixnity.messenger.compose.view.room.settings.addmembers.AddMembersToRoomViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.AudioRecordingAreaView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.AudioRecordingAreaViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.AudioReplyView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.AudioReplyViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.FileReplyView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.FileReplyViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ImageReplyDefaultView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ImageReplyDefaultViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ImageReplyView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ImageReplyViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.InputAreaView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.InputAreaViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.LocationReplyView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.LocationReplyViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.RedactionWarningView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.RedactionWarningViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ReplyToAreaView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ReplyToAreaViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.RoomHeaderView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.RoomHeaderViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ScrollToEndButtonView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.ScrollToEndButtonViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.SendAttachmentSendButtonView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.SendAttachmentSendButtonViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.SendAttachmentTitleView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.SendAttachmentTitleViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.SendAttachmentView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.SendAttachmentViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.TextReplyView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.TextReplyViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.TimelineView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.TimelineViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.TypingIndicatorView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.TypingIndicatorViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.UnknownReplyView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.UnknownReplyViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.VideoReplyDefaultView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.VideoReplyDefaultViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.VideoReplyView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.VideoReplyViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.EmptyTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.MessageReactionsView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.MessageReactionsViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.MessageTrustIndicatorView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.MessageTrustIndicatorViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.ReadMarkerView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.ReadMarkerViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.RedactedMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.RedactedMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.RedactedStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.RedactedStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementHolderView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementHolderViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementViewSelector
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementViewSelectorImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.ElementDetailsViewSelector
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.ElementDetailsViewSelectorImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.ImageTimelineElementDetailsView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.ImageTimelineElementDetailsViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.PdfTimelineElementDetailsView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.PdfTimelineElementDetailsViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.TimelineElementDetailsView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.details.getPlatformPdfReaderModule
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.file.FileBasedTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.file.FileBasedTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.EmoteRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.EmoteRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.EncryptedErrorTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.EncryptedErrorTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.EncryptedWaitTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.EncryptedWaitTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.FileBasedRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.FileBasedRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.FileRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.FileRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.ImageRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.ImageRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.LocationRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.LocationRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.NoticeRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.NoticeRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.RtcMemberMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.RtcMemberMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.StickerTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.StickerTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.TextRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.TextRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.UnknownRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.UnknownRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VerificationCancelTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VerificationCancelTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VerificationDoneMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VerificationDoneMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VerificationRequestRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VerificationRequestRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VideoRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.VideoRoomMessageTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.bubble.MessageBubbleView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.bubble.MessageBubbleViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.bubble.ReferencedMessagePillView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.bubble.ReferencedMessagePillViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataListItemView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataMessageHistoryListItemView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataMessageHistoryListItemViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataReadersAndReactionsListItemView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataReadersAndReactionsListItemViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataSenderListItemView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataSenderListItemViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadataViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.AvatarStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.AvatarStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.CanonicalAliasStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.CanonicalAliasStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.CreateStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.CreateStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.EncryptionStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.EncryptionStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.HistoryVisibilityStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.HistoryVisibilityStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.MemberStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.MemberStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.NameStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.NameStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.PowerLevelTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.PowerLevelTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.TombstoneStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.TombstoneStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.TopicStateTimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state.TopicStateTimelineElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.CreateNewChatOrGroupFloatingActionButton
import de.connect2x.trixnity.messenger.compose.view.roomlist.CreateNewChatOrGroupFloatingActionButtonImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.RoomListContainerView
import de.connect2x.trixnity.messenger.compose.view.roomlist.RoomListContainerViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.RoomListView
import de.connect2x.trixnity.messenger.compose.view.roomlist.RoomListViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewChatNewSearchViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewChatView
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewChatViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewGroupNewSearchViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewGroupOptionsView
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewGroupOptionsViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewGroupView
import de.connect2x.trixnity.messenger.compose.view.roomlist.create.CreateNewGroupViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.AccountAvatarView
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.AccountAvatarViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.AccountDataView
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.AccountDataViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.AccountOptionsView
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.AccountOptionsViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.CloseProfileView
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.CloseProfileViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.ShowSearchView
import de.connect2x.trixnity.messenger.compose.view.roomlist.header.ShowSearchViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.ArchivedRoomListElement
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.ArchivedRoomListElementImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.InviteRoomListElement
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.InviteRoomListElementImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.JoinedRoomListView
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.JoinedRoomListViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.KnockRoomListElement
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.KnockRoomListElementImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.RoomListElementContainerView
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.RoomListElementContainerViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.RoomListElementSymbolsView
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.RoomListElementSymbolsViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.RoomListElementView
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.RoomListElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.search.SearchGroupView
import de.connect2x.trixnity.messenger.compose.view.roomlist.search.SearchGroupViewImpl
import de.connect2x.trixnity.messenger.compose.view.roomlist.search.SearchUsersView
import de.connect2x.trixnity.messenger.compose.view.roomlist.search.SearchUsersViewImpl
import de.connect2x.trixnity.messenger.compose.view.root.MainView
import de.connect2x.trixnity.messenger.compose.view.root.MainViewImpl
import de.connect2x.trixnity.messenger.compose.view.root.MessengerView
import de.connect2x.trixnity.messenger.compose.view.root.MessengerViewImpl
import de.connect2x.trixnity.messenger.compose.view.root.SyncOverlayView
import de.connect2x.trixnity.messenger.compose.view.root.SyncOverlayViewImpl
import de.connect2x.trixnity.messenger.compose.view.search.UserSearchFieldView
import de.connect2x.trixnity.messenger.compose.view.search.UserSearchFieldViewImpl
import de.connect2x.trixnity.messenger.compose.view.search.UserSearchResultListView
import de.connect2x.trixnity.messenger.compose.view.search.UserSearchResultListViewImpl
import de.connect2x.trixnity.messenger.compose.view.search.UsersInGroupView
import de.connect2x.trixnity.messenger.compose.view.search.UsersInGroupViewImpl
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchFilterInputSelector
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchFilterInputSelectorImpl
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchFilterInputView
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchProviderToggleView
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchProviderToggleViewSelector
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchProviderToggleViewSelectorImpl
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchResultView
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchResultViewSelector
import de.connect2x.trixnity.messenger.compose.view.search.user.SearchResultViewSelectorImpl
import de.connect2x.trixnity.messenger.compose.view.search.user.UserSearchFieldNewSearchView
import de.connect2x.trixnity.messenger.compose.view.search.user.UserSearchFieldNewSearchViewImpl
import de.connect2x.trixnity.messenger.compose.view.search.user.homeserver.HomeserverSearchProviderToggleView
import de.connect2x.trixnity.messenger.compose.view.search.user.homeserver.HomeserverSearchResultElementView
import de.connect2x.trixnity.messenger.compose.view.search.user.homeserver.HomeserverSearchResultElementViewImpl
import de.connect2x.trixnity.messenger.compose.view.search.user.homeserver.HomeserverSearchResultView
import de.connect2x.trixnity.messenger.compose.view.settings.AccountSetupWizardStepList
import de.connect2x.trixnity.messenger.compose.view.settings.AccountSetupWizardStepListImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AccountSingleSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.AccountSingleSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AccountsSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.AccountsSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AdditionalAccountSetupWizardStep
import de.connect2x.trixnity.messenger.compose.view.settings.AdditionalAccountSetupWizardStepImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoImprintView
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoImprintViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoLicensesView
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoLicensesViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoPrivacyView
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoPrivacyViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoVersionView
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoVersionViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoView
import de.connect2x.trixnity.messenger.compose.view.settings.AppInfoViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsColorView
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsColorViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsSizeView
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsSizeViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsThemeView
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsThemeViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.AppearanceSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.AvatarCutterView
import de.connect2x.trixnity.messenger.compose.view.settings.AvatarCutterViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.BlockedContactsSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.BlockedContactsSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.DeviceSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.DeviceSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.ExperimentalSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.ExperimentalSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.LegalFooterView
import de.connect2x.trixnity.messenger.compose.view.settings.LegalFooterViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.NotificationsSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.NotificationsSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.PrivacySettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.PrivacySettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.ProfilesSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.ProfilesSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.settings.SettingsAccountCard
import de.connect2x.trixnity.messenger.compose.view.settings.SettingsAccountCardImpl
import de.connect2x.trixnity.messenger.compose.view.settings.UserSettingsView
import de.connect2x.trixnity.messenger.compose.view.settings.UserSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.sharing.ShareDataView
import de.connect2x.trixnity.messenger.compose.view.sharing.ShareDataViewImpl
import de.connect2x.trixnity.messenger.compose.view.space.SpaceSettingsView
import de.connect2x.trixnity.messenger.compose.view.space.SpaceSettingsViewImpl
import de.connect2x.trixnity.messenger.compose.view.theme.DefaultAccentColor
import de.connect2x.trixnity.messenger.compose.view.theme.DefaultAccentColorImpl
import de.connect2x.trixnity.messenger.compose.view.theme.DefaultSizes
import de.connect2x.trixnity.messenger.compose.view.theme.DefaultSizesImpl
import de.connect2x.trixnity.messenger.compose.view.theme.MessengerColorScheme
import de.connect2x.trixnity.messenger.compose.view.theme.MessengerColorSchemeImpl
import de.connect2x.trixnity.messenger.compose.view.theme.Theme
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeComponents
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeComponentsImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeDarkColorScheme
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeDarkColorSchemeImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeDarkMessengerColors
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeDarkMessengerColorsImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeHighContrastDarkColorScheme
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeHighContrastDarkColorSchemeImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeHighContrastLightColorScheme
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeHighContrastLightColorSchemeImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeLightColorScheme
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeLightColorSchemeImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeLightMessengerColors
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeLightMessengerColorsImpl
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeTypography
import de.connect2x.trixnity.messenger.compose.view.theme.ThemeTypographySystem
import de.connect2x.trixnity.messenger.compose.view.uia.UiaActionConfirmationView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaActionConfirmationViewImpl
import de.connect2x.trixnity.messenger.compose.view.uia.UiaDummyStepView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaDummyStepViewImpl
import de.connect2x.trixnity.messenger.compose.view.uia.UiaEmailIdentityStepView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaEmailIdentityStepViewImpl
import de.connect2x.trixnity.messenger.compose.view.uia.UiaFallbackFlowView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaFallbackFlowViewImpl
import de.connect2x.trixnity.messenger.compose.view.uia.UiaModalBoxView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaModalBoxViewImpl
import de.connect2x.trixnity.messenger.compose.view.uia.UiaMsisdnStepView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaMsisdnStepViewImpl
import de.connect2x.trixnity.messenger.compose.view.uia.UiaPasswordInputView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaPasswordInputViewImpl
import de.connect2x.trixnity.messenger.compose.view.uia.UiaRegistrationTokenView
import de.connect2x.trixnity.messenger.compose.view.uia.UiaRegistrationTokenViewImpl
import de.connect2x.trixnity.messenger.compose.view.util.CopyableUserId
import de.connect2x.trixnity.messenger.compose.view.util.CopyableUserIdImpl
import de.connect2x.trixnity.messenger.compose.view.util.DevInfoButton
import de.connect2x.trixnity.messenger.compose.view.util.DevInfoButtonImpl
import de.connect2x.trixnity.messenger.compose.view.util.UserIdText
import de.connect2x.trixnity.messenger.compose.view.util.UserIdTextImpl
import de.connect2x.trixnity.messenger.compose.view.verification.DeviceVerificationWizardView
import de.connect2x.trixnity.messenger.compose.view.verification.DeviceVerificationWizardViewImpl
import de.connect2x.trixnity.messenger.compose.view.verification.RedoSelfVerificationWizardView
import de.connect2x.trixnity.messenger.compose.view.verification.RedoSelfVerificationWizardViewImpl
import de.connect2x.trixnity.messenger.compose.view.verification.SelfVerificationWizardStepList
import de.connect2x.trixnity.messenger.compose.view.verification.SelfVerificationWizardStepListImpl
import de.connect2x.trixnity.messenger.compose.view.verification.SelfVerificationWizardView
import de.connect2x.trixnity.messenger.compose.view.verification.SelfVerificationWizardViewImpl
import de.connect2x.trixnity.messenger.internal.sort.SortableScope
import de.connect2x.trixnity.messenger.internal.sort.after
import de.connect2x.trixnity.messenger.internal.sort.sorted
import de.connect2x.trixnity.messenger.notification.getPlatformNotificationIconModule
import org.koin.core.definition.Definition
import org.koin.core.definition.KoinDefinition
import org.koin.core.module.Module
import org.koin.core.parameter.ParametersHolder
import org.koin.core.qualifier.named
import org.koin.core.scope.Scope
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * @param messengerConfiguration if this is the DI for the UI of a MatrixMessenger, then add the configuration, else
 *   `null`
 */
fun composeViewModule(messengerConfiguration: MatrixMessengerConfiguration?): Module = module {
    includes(
        i18nViewModule(),
        themeViewModule(),
        commonViewModule(),
        rootViewModule(),
        connectingViewModule(),
        filesViewModule(),
        profileViewModule(),
        roomListViewModule(),
        roomListHeaderViewModule(),
        createRoomsViewModule(messengerConfiguration),
        createRoomsNewSearchViewModule(messengerConfiguration),
        searchViewModule(),
        roomViewModule(),
        roomSettingsViewModule(messengerConfiguration?.features),
        timelineViewModule(messengerConfiguration),
        userSearchViewModule(),
        settingsViewModule(),
        appIconPainterModule(),
        verificationViewModule(),
        uiaViewModule(),
        getPlatformNotificationIconModule(),
        mediaViewModule(),
        utilViewModule(),
    )
}

fun themeViewModule(): Module = module {
    single<Theme> { ThemeImpl() }
    single<ThemeTypography>(named(FontKind.SYSTEM)) { ThemeTypographySystem() }
    single<ThemeComponents> { ThemeComponentsImpl() }
    single<DefaultAccentColor> { DefaultAccentColorImpl() }
    single<DefaultSizes> { DefaultSizesImpl() }
    single<MessengerColorScheme> { MessengerColorSchemeImpl(get(), get(), get(), get()) }
    single<ThemeLightColorScheme> { ThemeLightColorSchemeImpl() }
    single<ThemeDarkColorScheme> { ThemeDarkColorSchemeImpl() }
    single<ThemeHighContrastLightColorScheme> { ThemeHighContrastLightColorSchemeImpl(get()) }
    single<ThemeHighContrastDarkColorScheme> { ThemeHighContrastDarkColorSchemeImpl(get()) }
    single<ThemeLightMessengerColors> { ThemeLightMessengerColorsImpl() }
    single<ThemeDarkMessengerColors> { ThemeDarkMessengerColorsImpl() }
}

fun commonViewModule() = module { single<MatrixUsernameView> { MatrixUsernameViewImpl() } }

fun rootViewModule() = module {
    single<ClientView> { ClientViewImpl() }
    single<MainView> { MainViewImpl() }
    single<MessengerView> { MessengerViewImpl() }
}

fun connectingViewModule() = module {
    single<AddMatrixAccountView> { AddMatrixAccountViewImpl() }
    single<ServerDiscoveryStateView> { ServerDiscoveryStateViewImpl() }
    single<ServerInputFieldView> { ServerInputFieldViewImpl() }
    single<MatrixClientInitializationView> { MatrixClientInitializationViewImpl() }
    single<RemoveMatrixAccountView> { RemoveMatrixAccountViewImpl() }
    single<PasswordLoginView> { PasswordLoginViewImpl() }
    single<RegisterNewAccountView> { RegisterNewAccountViewImpl() }
    single<OAuth2AuthorizationCodeLoginView> { OAuth2AuthorizationCodeLoginViewImpl() }
    single<OAuth2DeviceAuthorizationLoginView> { OAuth2DeviceAuthorizationLoginViewImpl() }
    single<SSOLoginView> { SSOLoginViewImpl() }
    single<MatrixClientInitializationFailureView> { MatrixClientInitializationFailureViewImpl() }
    single<AdditionalConnectingWizardStep> { AdditionalConnectingWizardStepImpl() }
    single<SyncOverlayView> { SyncOverlayViewImpl() }
    single<LegalFooterView> { LegalFooterViewImpl() }
}

fun filesViewModule() = module {
    single<ShareDataView> { ShareDataViewImpl() }
    single<FilePickerTypeSelectionView> { FilePickerTypeSelectionViewImpl() }
}

fun mediaViewModule() = module { single<AudioPlayerView> { AudioPlayerViewImpl() } }

fun profileViewModule() = module {
    single<ProfilesView> { ProfilesViewImpl() }
    single<ProfileCreationView> { ProfileCreationViewImpl() }
    single<ProfileSelectionView> { ProfileSelectionViewImpl() }
    single<WithProfileSelectionView> { WithProfileSelectionViewImpl() }
}

fun roomListViewModule() = module {
    single<RoomListContainerView> { RoomListContainerViewImpl() }
    single<RoomListView> { RoomListViewImpl() }
    single<RoomListElementContainerView> { RoomListElementContainerViewImpl() }
    single<RoomListElementView> { RoomListElementViewImpl() }
    single<InviteRoomListElement> { InviteRoomListElementImpl() }
    single<ArchivedRoomListElement> { ArchivedRoomListElementImpl() }
    single<KnockRoomListElement> { KnockRoomListElementImpl() }
    single<JoinedRoomListView> { JoinedRoomListViewImpl() }
    single<RoomView> { RoomViewImpl() }
    single<JoinRoomActionView> { JoinRoomActionViewImpl() }
    single<CreateNewChatOrGroupFloatingActionButton> { CreateNewChatOrGroupFloatingActionButtonImpl() }
}

fun roomListHeaderViewModule() = module {
    single<AccountDataView> { AccountDataViewImpl() }
    single<AccountAvatarView> { AccountAvatarViewImpl() }
    single<CloseProfileView> { CloseProfileViewImpl() }
    single<ShowSearchView> { ShowSearchViewImpl() }
    single<AccountOptionsView> { AccountOptionsViewImpl() }
}

inline fun <reified F : SearchResultView<*>> Module.searchResultView(
    noinline definition: Scope.(ParametersHolder) -> F
) = single<SearchResultView<*>>(named<F>(), definition = definition)

inline fun <reified F : SearchProviderToggleView<*>> Module.searchProviderToggleView(
    noinline definition: Scope.(ParametersHolder) -> F
) = single<SearchProviderToggleView<*>>(named<F>(), definition = definition)

inline fun <reified F : SearchFilterInputView<*>> Module.searchFilterInputView(
    noinline definition: Scope.(ParametersHolder) -> F
) = single<SearchFilterInputView<*>>(named<F>(), definition = definition)

fun createRoomsViewModule(messengerConfiguration: MatrixMessengerConfiguration?) = module {
    // We have to do it here reliably as the order in which modules in a list of Koin modules is evaluated is an
    // implementation detail (current impl reverses the list, but that could change in the future)
    if (messengerConfiguration?.features?.enableNewSearch == true) {
        single<CreateNewChatView> { CreateNewChatNewSearchViewImpl() }
        single<CreateNewGroupView> { CreateNewGroupNewSearchViewImpl() }
    } else {
        single<CreateNewChatView> { CreateNewChatViewImpl() }
        single<CreateNewGroupView> { CreateNewGroupViewImpl() }
    }
    single<UsersInGroupView> { UsersInGroupViewImpl() }
    single<CreateNewGroupOptionsView> { CreateNewGroupOptionsViewImpl() }
}

fun createRoomsNewSearchViewModule(messengerConfiguration: MatrixMessengerConfiguration?) = module {
    if (messengerConfiguration?.features?.enableNewSearch == true) {
        searchProviderToggleView<HomeserverSearchProviderToggleView> { HomeserverSearchProviderToggleView() }
        searchResultView<HomeserverSearchResultView> { HomeserverSearchResultView() }
        single<HomeserverSearchResultElementView> { HomeserverSearchResultElementViewImpl() }
        single<SearchResultViewSelector> { SearchResultViewSelectorImpl(getAll()) }
        single<SearchProviderToggleViewSelector> { SearchProviderToggleViewSelectorImpl(getAll()) }
        single<UserSearchFieldNewSearchView> { UserSearchFieldNewSearchViewImpl() }
    }
}

fun searchViewModule() = module {
    single<SearchGroupView> { SearchGroupViewImpl() }
    single<SearchUsersView> { SearchUsersViewImpl() }
    single<SearchFilterInputSelector> { SearchFilterInputSelectorImpl(getAll()) }
}

fun roomViewModule() = module {
    single<RoomListElementView> { RoomListElementViewImpl() }
    single<RoomListElementSymbolsView> { RoomListElementSymbolsViewImpl() }
    single<SearchUsersSettingsView> { SearchUsersSettingsViewImpl() }
}

inline fun <reified F : TimelineElementMetadataListItemView> Module.timelineElementMetadataListItemView(
    noinline definition: Definition<F>,
    noinline configure: SortableScope<TimelineElementMetadataListItemView>.() -> Unit = {},
): KoinDefinition<out TimelineElementMetadataListItemView> {
    return single<F>(named<F>(), definition = definition).bind<TimelineElementMetadataListItemView>().sorted(configure)
}

fun roomSettingsViewModule(features: MatrixMessengerConfiguration.Features? = null) = module {
    single<RoomSettingsView> { RoomSettingsViewImpl() }
    single<SpaceSettingsView> { SpaceSettingsViewImpl() }
    single<TimelineElementMetadataView> { TimelineElementMetadataViewImpl() }
    single<ChangeRoomAvatarView> { ChangeRoomAvatarViewImpl() }
    single<RoomSettingsNameView> { RoomSettingsNameViewImpl() }
    single<TimelineElementDevInfoView> { TimelineElementDevInfoViewImpl() }
    single<RoomDevInfoView> { RoomDevInfoViewImpl() }
    single<RoomSettingsTopicView> { RoomSettingsTopicViewImpl() }
    single<RoomSettingsMemberListView> { RoomSettingsMemberListViewImpl() }
    single<RoomSettingsMemberListElementView> { RoomSettingsMemberListElementViewImpl() }
    single<RoomSettingsSecurityView> { RoomSettingsSecurityViewImpl() }
    single<RoomSettingsNotificationsView> { RoomSettingsNotificationsViewImpl() }
    single<RoomSettingsExportRoomView> { RoomSettingsExportRoomViewImpl() }
    single<RoomSettingsLeaveRoomView> { RoomSettingsLeaveRoomViewImpl() }
    single<RoomSettingsHistoryVisibilityView> { RoomSettingsHistoryVisibilityViewImpl() }
    single<RoomSettingsJoinRulesView> { RoomSettingsJoinRulesViewImpl() }
    single<ExportRoomView> { ExportRoomViewImpl() }
    single<ChangePowerLevelView> { ChangePowerLevelViewImpl() }
    single<EventContentSerializerMappings> { EventContentSerializerMappings.default }
    single<UserProfileView> { UserProfileViewImpl() }

    single<RoomSettingsPowerlevelView> {
        if (features?.enablePowerlevelEventConfigurationInRoomSettings == true) RoomSettingsPowerlevelViewImpl()
        else RoomSettingsPowerlevelViewImplEmpty()
    }

    single<AddMembersToRoomView> {
        if (features?.enableNewSearch == true) {
            AddMembersToRoomNewSearchViewImpl()
        } else {
            AddMembersToRoomViewImpl()
        }
    }

    // sorted timeline element metadata sections
    timelineElementMetadataListItemView<TimelineElementMetadataSenderListItemView>({
        TimelineElementMetadataSenderListItemViewImpl()
    }) {}

    timelineElementMetadataListItemView<TimelineElementMetadataMessageHistoryListItemView>({
        TimelineElementMetadataMessageHistoryListItemViewImpl()
    }) {
        after<TimelineElementMetadataSenderListItemView>()
    }

    timelineElementMetadataListItemView<TimelineElementMetadataReadersAndReactionsListItemView>({
        TimelineElementMetadataReadersAndReactionsListItemViewImpl()
    }) {
        after<TimelineElementMetadataMessageHistoryListItemView>()
    }
}

inline fun <reified F : TimelineElementView<*>> Module.timelineElementView(
    noinline definition: Scope.(ParametersHolder) -> F
) = single<F>(named<F>(), definition = definition).bind<TimelineElementView<*>>()

inline fun <reified F : TimelineElementDetailsView<*>> Module.timelineElementDetailsView(
    noinline definition: Scope.(ParametersHolder) -> F
) = single<F>(named<F>(), definition = definition).bind<TimelineElementDetailsView<*>>()

fun timelineViewModule(messengerConfiguration: MatrixMessengerConfiguration?) = module {
    timelineElementView<EmptyTimelineElementView> { EmptyTimelineElementView }
    timelineElementView<EncryptedErrorTimelineElementView> { EncryptedErrorTimelineElementViewImpl() }
    timelineElementView<EncryptedWaitTimelineElementView> { EncryptedWaitTimelineElementViewImpl() }
    timelineElementView<RedactedMessageTimelineElementView> { RedactedMessageTimelineElementViewImpl() }
    timelineElementView<RedactedStateTimelineElementView> { RedactedStateTimelineElementViewImpl() }
    timelineElementView<AudioRoomMessageTimelineElementView> { AudioRoomMessageTimelineElementViewImpl() }
    timelineElementView<EmoteRoomMessageTimelineElementView> { EmoteRoomMessageTimelineElementViewImpl() }
    timelineElementView<FileRoomMessageTimelineElementView> { FileRoomMessageTimelineElementViewImpl() }
    timelineElementView<ImageRoomMessageTimelineElementView> { ImageRoomMessageTimelineElementViewImpl() }
    timelineElementView<LocationRoomMessageTimelineElementView> { LocationRoomMessageTimelineElementViewImpl() }
    timelineElementView<RtcMemberMessageTimelineElementView> { RtcMemberMessageTimelineElementViewImpl() }
    timelineElementView<StickerTimelineElementView> { StickerTimelineElementViewImpl() }
    timelineElementView<NoticeRoomMessageTimelineElementView> { NoticeRoomMessageTimelineElementViewImpl() }
    timelineElementView<TextRoomMessageTimelineElementView> { TextRoomMessageTimelineElementViewImpl() }
    timelineElementView<VideoRoomMessageTimelineElementView> { VideoRoomMessageTimelineElementViewImpl() }
    timelineElementView<VerificationRequestRoomMessageTimelineElementView> {
        VerificationRequestRoomMessageTimelineElementViewImpl()
    }
    timelineElementView<VerificationDoneMessageTimelineElementView> { VerificationDoneMessageTimelineElementViewImpl() }
    timelineElementView<VerificationCancelTimelineElementView> { VerificationCancelTimelineElementViewImpl() }
    timelineElementView<UnknownRoomMessageTimelineElementView> { UnknownRoomMessageTimelineElementViewImpl() }
    timelineElementView<AvatarStateTimelineElementView> { AvatarStateTimelineElementViewImpl() }
    timelineElementView<CanonicalAliasStateTimelineElementView> { CanonicalAliasStateTimelineElementViewImpl() }
    timelineElementView<CreateStateTimelineElementView> { CreateStateTimelineElementViewImpl() }
    timelineElementView<EncryptionStateTimelineElementView> { EncryptionStateTimelineElementViewImpl() }
    timelineElementView<HistoryVisibilityStateTimelineElementView> { HistoryVisibilityStateTimelineElementViewImpl() }
    timelineElementView<PowerLevelTimelineElementView> { PowerLevelTimelineElementViewImpl() }
    timelineElementView<TombstoneStateTimelineElementView> { TombstoneStateTimelineElementViewImpl() }
    timelineElementView<MemberStateTimelineElementView> { MemberStateTimelineElementViewImpl() }
    timelineElementView<NameStateTimelineElementView> { NameStateTimelineElementViewImpl() }
    timelineElementView<TopicStateTimelineElementView> { TopicStateTimelineElementViewImpl() }
    includes(timelineElementDetailsViewsModule(messengerConfiguration))
    single<TimelineElementViewSelector> { TimelineElementViewSelectorImpl(getAll()) }
    single<ElementDetailsViewSelector> { ElementDetailsViewSelectorImpl(getAll()) }

    single<RoomHeaderView> { RoomHeaderViewImpl() }
    single<InputAreaView> { InputAreaViewImpl() }
    single<AudioRecordingAreaView> { AudioRecordingAreaViewImpl() }
    single<TimelineView> { TimelineViewImpl() }
    single<TimelineElementHolderView> { TimelineElementHolderViewImpl() }
    single<ScrollToEndButtonView> { ScrollToEndButtonViewImpl() }
    single<MessageBubbleView> { MessageBubbleViewImpl() }
    single<MessageReactionsView> { MessageReactionsViewImpl() }
    single<FileBasedTimelineElementView> { FileBasedTimelineElementViewImpl() }
    single<FileBasedRoomMessageTimelineElementView> { FileBasedRoomMessageTimelineElementViewImpl() }
    single<MessageTrustIndicatorView> { MessageTrustIndicatorViewImpl() }
    single<ReadMarkerView> { ReadMarkerViewImpl() }
    single<ReplyToAreaView> { ReplyToAreaViewImpl() }
    single<TextReplyView> { TextReplyViewImpl() }
    single<ImageReplyView> { ImageReplyViewImpl() }
    single<ImageReplyDefaultView> { ImageReplyDefaultViewImpl() }
    single<VideoReplyView> { VideoReplyViewImpl() }
    single<VideoReplyDefaultView> { VideoReplyDefaultViewImpl() }
    single<AudioReplyView> { AudioReplyViewImpl() }
    single<FileReplyView> { FileReplyViewImpl() }
    single<LocationReplyView> { LocationReplyViewImpl() }
    single<UnknownReplyView> { UnknownReplyViewImpl() }
    single<SendAttachmentSendButtonView> { SendAttachmentSendButtonViewImpl() }
    single<SendAttachmentView> { SendAttachmentViewImpl() }
    single<SendAttachmentTitleView> { SendAttachmentTitleViewImpl() }
    single<TypingIndicatorView> { TypingIndicatorViewImpl() }
    single<RedactionWarningView> { RedactionWarningViewImpl() }
    single<ReferencedMessagePillView> { ReferencedMessagePillViewImpl() }
}

fun timelineElementDetailsViewsModule(messengerConfiguration: MatrixMessengerConfiguration?) = module {
    timelineElementDetailsView<ImageTimelineElementDetailsView> { ImageTimelineElementDetailsViewImpl() }
    if (messengerConfiguration?.features?.enablePdfReader == true) {
        includes(getPlatformPdfReaderModule())
        timelineElementDetailsView<PdfTimelineElementDetailsView> { PdfTimelineElementDetailsViewImpl() }
    }
}

fun userSearchViewModule() = module {
    single<UserSearchFieldView> { UserSearchFieldViewImpl() }
    single<UserSearchResultListView> { UserSearchResultListViewImpl() }
}

fun settingsViewModule() = module {
    single<AppearanceSettingsView> { AppearanceSettingsViewImpl() }
    single<AppearanceSettingsThemeView> { AppearanceSettingsThemeViewImpl() }
    single<AppearanceSettingsColorView> { AppearanceSettingsColorViewImpl() }
    single<AppearanceSettingsSizeView> { AppearanceSettingsSizeViewImpl() }
    single<AppInfoView> { AppInfoViewImpl() }
    single<AppInfoVersionView> { AppInfoVersionViewImpl() }
    single<AppInfoPrivacyView> { AppInfoPrivacyViewImpl() }
    single<AppInfoImprintView> { AppInfoImprintViewImpl() }
    single<AppInfoLicensesView> { AppInfoLicensesViewImpl() }
    single<AvatarCutterView> { AvatarCutterViewImpl() }
    single<BlockedContactsSettingsView> { BlockedContactsSettingsViewImpl() }
    single<DeviceSettingsView> { DeviceSettingsViewImpl() }
    single<ExperimentalSettingsView> { ExperimentalSettingsViewImpl() }
    single<NotificationsSettingsView> { NotificationsSettingsViewImpl() }
    single<PrivacySettingsView> { PrivacySettingsViewImpl() }
    single<AccountsSettingsView> { AccountsSettingsViewImpl() }
    single<AccountSingleSettingsView> { AccountSingleSettingsViewImpl() }
    single<UserSettingsView> { UserSettingsViewImpl() }
    single<ProfilesSettingsView> { ProfilesSettingsViewImpl() }
    single<AdditionalAccountSetupWizardStep> { AdditionalAccountSetupWizardStepImpl() }
    single<AccountSetupWizardStepList> { AccountSetupWizardStepListImpl(get<MatrixMessengerConfiguration>().features) }
    single<SelfVerificationWizardStepList> {
        SelfVerificationWizardStepListImpl(get<MatrixMessengerConfiguration>().features)
    }
    single<SelfVerificationWizardView>(named("v1")) { SelfVerificationWizardViewImpl() }
    single<de.connect2x.trixnity.messenger.compose.view.verification.v2.SelfVerificationWizardView> {
        de.connect2x.trixnity.messenger.compose.view.verification.v2.SelfVerificationWizardViewImpl()
    }
    single<DeviceVerificationWizardView> { DeviceVerificationWizardViewImpl() }
    single<SettingsAccountCard> { SettingsAccountCardImpl() }
}

fun verificationViewModule() = module {
    single<RedoSelfVerificationWizardView> { RedoSelfVerificationWizardViewImpl() }
}

fun uiaViewModule() = module {
    single<UiaModalBoxView> { UiaModalBoxViewImpl() }
    single<UiaPasswordInputView> { UiaPasswordInputViewImpl() }
    single<UiaRegistrationTokenView> { UiaRegistrationTokenViewImpl() }
    single<UiaFallbackFlowView> { UiaFallbackFlowViewImpl() }
    single<UiaDummyStepView> { UiaDummyStepViewImpl() }
    single<UiaActionConfirmationView> { UiaActionConfirmationViewImpl() }
    single<UiaEmailIdentityStepView> { UiaEmailIdentityStepViewImpl() }
    single<UiaMsisdnStepView> { UiaMsisdnStepViewImpl() }
}

fun utilViewModule() = module {
    single<CopyableUserId> { CopyableUserIdImpl() }
    single<UserIdText> { UserIdTextImpl() }
    single<DevInfoButton> { DevInfoButtonImpl() }
}
