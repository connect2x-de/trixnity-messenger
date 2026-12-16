package de.connect2x.trixnity.messenger.viewmodel.roomlist

import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.start
import de.connect2x.lognity.api.logger.error
import de.connect2x.trixnity.client.media
import de.connect2x.trixnity.client.notification
import de.connect2x.trixnity.client.room
import de.connect2x.trixnity.client.room.getState
import de.connect2x.trixnity.client.rtc
import de.connect2x.trixnity.client.store.RoomOutboxMessage
import de.connect2x.trixnity.client.store.TimelineEvent
import de.connect2x.trixnity.client.store.eventId
import de.connect2x.trixnity.client.store.originTimestamp
import de.connect2x.trixnity.client.store.sender
import de.connect2x.trixnity.client.user
import de.connect2x.trixnity.clientserverapi.client.SyncState
import de.connect2x.trixnity.core.MSC4143
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.m.MarkedUnreadEventContent
import de.connect2x.trixnity.core.model.events.m.Presence
import de.connect2x.trixnity.core.model.events.m.ReceiptType
import de.connect2x.trixnity.core.model.events.m.RelatesTo
import de.connect2x.trixnity.core.model.events.m.StickerEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationCancelEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationDoneEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationStep
import de.connect2x.trixnity.core.model.events.m.room.CreateEventContent
import de.connect2x.trixnity.core.model.events.m.room.HistoryVisibilityEventContent
import de.connect2x.trixnity.core.model.events.m.room.JoinRulesEventContent
import de.connect2x.trixnity.core.model.events.m.room.Membership
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.FileBased
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.Location
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.TextBased
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.Unknown
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.VerificationRequest
import de.connect2x.trixnity.core.model.events.m.room.bodyWithoutFallback
import de.connect2x.trixnity.core.model.events.m.rtc.RtcMemberEventContent
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.abi.TrixnityMessengerCallApi
import de.connect2x.trixnity.messenger.isRelevantTimelineEvent
import de.connect2x.trixnity.messenger.util.LeaveRoom
import de.connect2x.trixnity.messenger.util.getNotificationDisplayCount
import de.connect2x.trixnity.messenger.viewmodel.MatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.UserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.i18n
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.BaseTimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.EventIdOrTransactionId
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.EventIdOrTransactionId.Companion.EventIdOrTransactionId
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.OutboxElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.OutboxElementHolderViewModelFactory
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModelFactory
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.isReplacementFor
import de.connect2x.trixnity.messenger.viewmodel.toUserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.util.Initials
import de.connect2x.trixnity.messenger.viewmodel.util.RoomInviter
import de.connect2x.trixnity.messenger.viewmodel.util.RoomName
import de.connect2x.trixnity.messenger.viewmodel.util.RoomPresence
import de.connect2x.trixnity.messenger.viewmodel.util.UserBlocking
import de.connect2x.trixnity.messenger.viewmodel.util.avatarSize
import de.connect2x.trixnity.messenger.viewmodel.util.debounceAfterFirst
import de.connect2x.trixnity.messenger.viewmodel.util.formatDate
import de.connect2x.trixnity.messenger.viewmodel.util.formatTime
import de.connect2x.trixnity.messenger.viewmodel.util.formatTimestamp
import de.connect2x.trixnity.messenger.viewmodel.util.hasConnection
import de.connect2x.trixnity.messenger.viewmodel.util.previewImageByteArray
import de.connect2x.trixnity.messenger.viewmodel.util.typingInfo
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.component.get
import org.koin.core.component.inject

interface RoomListElementViewModelFactory {
    fun create(
        viewModelContext: MatrixClientViewModelContext,
        roomId: RoomId,
        onRoomSelected: () -> Unit,
        onCloseRoom: () -> Unit,
    ): RoomListElementViewModel = RoomListElementViewModelImpl(viewModelContext, roomId, onRoomSelected, onCloseRoom)

    companion object : RoomListElementViewModelFactory
}

interface RoomListElementViewModel {
    val account: UserId
    val roomId: RoomId
    val isLoaded: StateFlow<Boolean>
    val error: StateFlow<String?>
    val isDirect: StateFlow<Boolean?>
    val isInvite: StateFlow<Boolean?>
    val isLeave: StateFlow<Boolean?>
    val isKnock: StateFlow<Boolean?>
    val inviterUserInfo: StateFlow<UserInfoElement?>
    val isEncrypted: StateFlow<Boolean?>
    val isPublic: StateFlow<Boolean?>
    @TrixnityMessengerCallApi val hasRunningCall: StateFlow<Boolean>
    val roomName: StateFlow<String?>
    val roomImageInitials: StateFlow<String?>
    val roomImage: StateFlow<ByteArray?>
    @Deprecated(
        "Deprecated due to the addition of lastEventViewModel, allowing for flexible last message calculation depending on the event"
    )
    val lastMessage: StateFlow<String?>
    val lastEventViewModel: StateFlow<BaseTimelineElementHolderViewModel?>
    val usersTyping: StateFlow<String?>
    val time: StateFlow<String?>
    val isUnread: StateFlow<Boolean?>
    val notificationCount: StateFlow<String?>
    val presence: StateFlow<Presence?>
    val accountColor: StateFlow<Long?>
    val rejectInvitationInProgress: StateFlow<Boolean>

    fun unknock()

    fun acceptInvitation()

    fun rejectInvitation()

    fun rejectInvitationAndBlockInviter()

    fun leaveRoom()

    fun forgetRoom()

    fun clearError()

    fun markUnread()

    fun markRead()
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, MSC4143::class)
open class RoomListElementViewModelImpl(
    private val viewModelContext: MatrixClientViewModelContext,
    override val roomId: RoomId,
    private val onRoomSelected: () -> Unit,
    private val onRoomClose: () -> Unit,
) : MatrixClientViewModelContext by viewModelContext, RoomListElementViewModel {
    private val messengerConfiguration by inject<MatrixMessengerConfiguration>()
    private val roomInviter = get<RoomInviter>()
    private val roomPresence = get<RoomPresence>()
    private val roomNameCalculations = get<RoomName>()
    private val initials = get<Initials>()
    private val clock = get<Clock>()
    private val timeZone = get<TimeZone>()
    private val userBlocking = get<UserBlocking>()
    private val leaveRoom = get<LeaveRoom>()

    private val timelineElementViewModelFactorySelector = get<TimelineElementHolderViewModelFactory>()
    private val outboxElementViewModelFactorySelector = get<OutboxElementHolderViewModelFactory>()

    private val roomFlow =
        matrixClient.room.getById(roomId).filterNotNull().shareIn(coroutineScope, WhileSubscribed(), 1)

    private data class PendingSend(val transactionId: String, val previousEventId: EventId?)

    private var pendingSend: PendingSend? = null

    override val accountColor: StateFlow<Long?> =
        get<MatrixMessengerSettingsHolder>()
            .map {
                if (it.base.accounts.size > 1) {
                    it.base.accounts[userId]?.base?.displayColor
                } else null
            }
            .stateIn(coroutineScope, WhileSubscribed(), null)
    override val account: UserId = matrixClient.userId
    override val error = MutableStateFlow<String?>(null)
    override val isDirect: StateFlow<Boolean?> =
        roomFlow.map { it.isDirect }.stateIn(coroutineScope, WhileSubscribed(), null)
    override val isInvite: StateFlow<Boolean?> =
        roomFlow.map { it.membership == Membership.INVITE }.stateIn(coroutineScope, WhileSubscribed(), null)
    override val isKnock: StateFlow<Boolean?> =
        roomFlow.map { it.membership == Membership.KNOCK }.stateIn(coroutineScope, WhileSubscribed(), null)
    override val isLeave: StateFlow<Boolean?> =
        roomFlow.map { it.membership == Membership.LEAVE }.stateIn(coroutineScope, WhileSubscribed(), null)

    private val maxThumbnailSize = messengerConfiguration.downloadLimits.thumbnail

    override val inviterUserInfo: StateFlow<UserInfoElement?> =
        combine(isInvite.filterNotNull(), roomFlow) { isInvite, room ->
                if (isInvite) {
                    room.roomId
                } else {
                    null
                }
            }
            .flatMapLatest { roomId ->
                if (roomId != null) {
                    roomInviter.getInviter(matrixClient, roomId)?.let { inviterUserId ->
                        matrixClient.user.getById(roomId, inviterUserId).filterNotNull().map {
                            it.toUserInfoElement(
                                coroutineScope,
                                matrixClient,
                                initials,
                                inviterUserId,
                                maxThumbnailSize,
                            )
                        }
                    } ?: flowOf(null)
                } else {
                    flowOf(null)
                }
            }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    override val isEncrypted: StateFlow<Boolean?> =
        roomFlow.map { it.encrypted }.stateIn(coroutineScope, WhileSubscribed(), null)

    override val isPublic: StateFlow<Boolean?> =
        combine(
                matrixClient.room.getState<HistoryVisibilityEventContent>(roomId).map {
                    it?.content?.historyVisibility == HistoryVisibilityEventContent.HistoryVisibility.WORLD_READABLE
                },
                matrixClient.room.getState<JoinRulesEventContent>(roomId).map {
                    it?.content?.joinRule == JoinRulesEventContent.JoinRule.Public
                },
            ) { a, b ->
                a || b
            }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    @TrixnityMessengerCallApi
    override val hasRunningCall: StateFlow<Boolean> =
        if (messengerConfiguration.features.enableVideoCalls) {
            matrixClient.rtc
                .getMembers(roomId)
                .map { slots ->
                    slots.values.any { members ->
                        members.values.any { event -> event.content is RtcMemberEventContent.Join }
                    }
                }
                .stateIn(coroutineScope, WhileSubscribed(), false)
        } else MutableStateFlow(false)

    override val roomName: StateFlow<String?> =
        roomNameCalculations.getRoomName(roomId, matrixClient).stateIn(coroutineScope, WhileSubscribed(), null)

    override val roomImageInitials: StateFlow<String?> =
        roomNameCalculations
            .getRoomName(roomId, matrixClient, formatted = false)
            .map { initials.compute(it) }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    override val roomImage: StateFlow<ByteArray?> =
        roomFlow
            .map { room ->
                room.avatarUrl?.let { avatarUrl ->
                    matrixClient.media
                        .getThumbnail(avatarUrl, avatarSize().toLong(), avatarSize().toLong(), maxThumbnailSize)
                        .fold(
                            onSuccess = { it.toByteArray(coroutineScope, maxSize = maxThumbnailSize) },
                            onFailure = {
                                log.error(it) { "Cannot load user avatar." }
                                null
                            },
                        )
                }
            }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    private val lastRelevantTimelineEventFlowFlow =
        roomFlow
            .map { room ->
                val lastRelevantEventId = room.lastRelevantEventId
                if (lastRelevantEventId != null)
                    matrixClient.room.getTimelineEvent(roomId = roomId, eventId = lastRelevantEventId)
                else null
            }
            .distinctUntilChanged()
            .shareIn(coroutineScope, WhileSubscribed(), 1)

    private val outboxFlow =
        matrixClient.room.getOutbox(roomId).distinctUntilChanged().shareIn(coroutineScope, WhileSubscribed(), 1)

    private val draftEventFlow =
        if (get<MatrixMessengerConfiguration>().features.enableMessageDrafts) {
                matrixClient.room.getDraftMessage(roomId).distinctUntilChanged()
            } else {
                flowOf(null)
            }
            .shareIn(coroutineScope, WhileSubscribed(), replay = 1)

    private val lastRelevantTimelineEventMessage = draftEventFlow.flatMapLatest { draftEvent ->
        if (draftEvent != null) {
            val draftMessageContent = getDraftMessageContent(draftEvent)
            val draftMessage =
                if (draftMessageContent != null) {
                    "${i18n.roomListDraft()}: $draftMessageContent"
                } else null
            flowOf(draftMessage)
        } else {
            lastRelevantTimelineEventFlowFlow.flatMapLatest { lastRelevantTimelineEventFlow ->
                if (lastRelevantTimelineEventFlow == null) return@flatMapLatest flowOf("")
                val sender =
                    lastRelevantTimelineEventFlow.filterNotNull().firstOrNull()?.event?.sender
                        ?: return@flatMapLatest flowOf("")
                combine(
                        matrixClient.user.getById(roomId, sender),
                        matrixClient.room.getById(roomId).map { it?.isDirect == true }.distinctUntilChanged(),
                    ) { senderUser, isDirect ->
                        val isByMe = matrixClient.userId == sender
                        val sender =
                            if (isByMe) {
                                i18n.roomListYou()
                            } else {
                                senderUser?.name ?: sender
                            }
                        if (isDirect && isByMe.not()) null else sender
                    }
                    .flatMapLatest { senderName ->
                        lastRelevantTimelineEventFlow.map { lastRelevantTimelineEvent ->
                            if (lastRelevantTimelineEvent != null) {
                                val message = timelineEventTypeDescription(lastRelevantTimelineEvent)
                                senderName?.let { "$it: $message" } ?: message
                            } else ""
                        }
                    }
            }
        }
    }

    @Deprecated(
        "Deprecated due to the addition of lastEventViewModel, allowing for flexible last message calculation depending on the event"
    )
    override val lastMessage: StateFlow<String?> =
        combine(lastRelevantTimelineEventMessage, isInvite.filterNotNull()) { message, isInvite ->
                if (isInvite) {
                    val inviter = roomNameCalculations.getInviterName(roomId, matrixClient)
                    i18n.roomListInvitationFrom(inviter)
                } else {
                    message
                }
            }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    private data class BaseTimelineElementHolderViewModelWrapper(
        val viewModel: BaseTimelineElementHolderViewModel,
        val lifecycle: LifecycleRegistry,
        val outboxMessage: MutableStateFlow<RoomOutboxMessage<*>>?,
    )

    private var elementCache: Pair<EventIdOrTransactionId, BaseTimelineElementHolderViewModelWrapper>? = null

    override val lastEventViewModel =
        draftEventFlow
            .transformLatest { draftEvent ->
                if (draftEvent != null) {
                    log.trace { "Replacing last event of room $roomId with draft ($draftEvent)" }
                    emitOutboxPreview(draftEvent)
                } else {

                    combine(outboxFlow, lastRelevantTimelineEventFlowFlow) { outboxEvents, lastRelevantTimelineEventFlow
                            ->
                            outboxEvents to lastRelevantTimelineEventFlow
                        }
                        .collectLatest { (outboxEvents, lastRelevantTimelineEventFlow) ->
                            val lastRelevantTimelineEvent =
                                lastRelevantTimelineEventFlow?.filterNotNull()?.firstOrNull()
                            val lastRelevantOutboxEventFlow =
                                if (outboxEvents.isEmpty()) flowOf(null)
                                else
                                    combine(outboxEvents) { outboxEventsList ->
                                            outboxEventsList.filterNotNull().lastOrNull { outboxMessage ->
                                                val isRelevantEvent =
                                                    isRelevantTimelineEvent(
                                                        outboxMessage.content,
                                                        ignoreReplacedEvents = true,
                                                    )
                                                val replacesLastEvent =
                                                    lastRelevantTimelineEvent?.eventId?.let {
                                                        outboxMessage.isReplacementFor(roomId, it)
                                                    } ?: false
                                                isRelevantEvent || replacesLastEvent
                                            }
                                        }
                                        .map { message ->
                                            message?.takeIf {
                                                it.sentAt == null ||
                                                    awaitingSync(it, lastRelevantTimelineEvent?.eventId)
                                            }
                                        }
                                        .distinctUntilChanged()
                            lastRelevantOutboxEventFlow.collect { lastRelevantOutboxEvent ->
                                if (lastRelevantOutboxEvent != null) {
                                    log.trace {
                                        "Replacing last event of room $roomId with event from outbox ($lastRelevantOutboxEvent)"
                                    }
                                    if (pendingSend?.transactionId != lastRelevantOutboxEvent.transactionId) {
                                        pendingSend =
                                            PendingSend(
                                                lastRelevantOutboxEvent.transactionId,
                                                lastRelevantTimelineEvent?.eventId,
                                            )
                                    }
                                    emitOutboxPreview(lastRelevantOutboxEvent)
                                } else {
                                    pendingSend = null
                                    if (lastRelevantTimelineEvent != null) {
                                        log.trace {
                                            "Replacing last event of room $roomId with event from timeline ($lastRelevantTimelineEvent)"
                                        }
                                        val eventIdOrTransactionId =
                                            EventIdOrTransactionId(lastRelevantTimelineEvent.eventId)

                                        createAndEmitViewModelForEvent(eventIdOrTransactionId) { context ->
                                            val formattedDate =
                                                formatDate(
                                                    Instant.fromEpochMilliseconds(
                                                            lastRelevantTimelineEvent.originTimestamp
                                                        )
                                                        .toLocalDateTime(timeZone)
                                                )
                                            val formattedTime =
                                                formatTime(
                                                    Instant.fromEpochMilliseconds(
                                                            lastRelevantTimelineEvent.originTimestamp
                                                        )
                                                        .toLocalDateTime(timeZone)
                                                )

                                            timelineElementViewModelFactorySelector.create(
                                                viewModelContext = context,
                                                key = lastRelevantTimelineEvent.eventId.full,
                                                timelineEventFlow = lastRelevantTimelineEventFlow.filterNotNull(),
                                                roomId = roomId,
                                                eventId = lastRelevantTimelineEvent.eventId,
                                                sender = lastRelevantTimelineEvent.sender,
                                                formattedDate = formattedDate,
                                                formattedTime = formattedTime,
                                                showUnreadMarker = flowOf(false),
                                                showLoadingIndicatorBefore = flowOf(false),
                                                showLoadingIndicatorAfter = flowOf(false),
                                                ignoreReplacedEvents = false,
                                                getReceipts = { flowOf() },
                                                onMessageReplace = { _, _ -> },
                                                onMessageReply = { _, _ -> },
                                                onMessageReport = { _, _ -> },
                                                onOpenMention = { _, _ -> },
                                                onOpenMetadata = {},
                                                jumpTo = { _, _ -> },
                                            )
                                        }
                                    } else {
                                        log.trace { "No last element of room $roomId found, returning null" }
                                        elementCache?.second?.lifecycle?.destroy()
                                        elementCache = null
                                        emit(null)
                                    }
                                }
                            }
                        }
                }
            }
            .distinctUntilChanged()
            .debounceAfterFirst(
                250.milliseconds
            ) // Wait a few moments for the timeline to catch up with sent outbox events
            .stateIn(coroutineScope, WhileSubscribed(), null)

    // A send response can precede sync. Keep only the pending preview while the timeline is unchanged.
    private fun awaitingSync(message: RoomOutboxMessage<*>, timelineEventId: EventId?): Boolean {
        val pending = pendingSend ?: return false
        return pending.transactionId == message.transactionId &&
            pending.previousEventId == timelineEventId &&
            message.eventId != timelineEventId &&
            message.content.relatesTo !is RelatesTo.Replace
    }

    private suspend fun FlowCollector<BaseTimelineElementHolderViewModel>.emitOutboxPreview(
        message: RoomOutboxMessage<*>
    ) {
        // Drafts keep their transaction ID when sent. Keep the last content visible until the next preview is ready.
        val key = EventIdOrTransactionId(message.transactionId)
        val content =
            elementCache?.takeIf { it.first == key }?.second?.outboxMessage
                ?: MutableStateFlow<RoomOutboxMessage<*>>(message)
        content.value = message
        createAndEmitViewModelForEvent(key, content) { context ->
            val createdAt = message.createdAt.toLocalDateTime(timeZone)
            outboxElementViewModelFactorySelector.create(
                viewModelContext = context,
                key = message.transactionId,
                outboxMessageFlow = content,
                roomId = roomId,
                transactionId = message.transactionId,
                formattedDate = formatDate(createdAt),
                formattedTime = formatTime(createdAt),
                onOpenMention = { _, _ -> },
                jumpTo = { _, _ -> },
                ignoreReplacedEvents = false,
            )
        }
    }

    private suspend fun FlowCollector<BaseTimelineElementHolderViewModel>.createAndEmitViewModelForEvent(
        cacheKey: EventIdOrTransactionId,
        outboxMessage: MutableStateFlow<RoomOutboxMessage<*>>? = null,
        builder: (MatrixClientViewModelContext) -> BaseTimelineElementHolderViewModel,
    ) {
        // A previous collection may have been cancelled while loading or debouncing this event.
        val viewModel = getOrCreateViewModel(cacheKey, outboxMessage, builder)
        viewModel.awaitLoading()
        emit(viewModel)
    }

    private fun getOrCreateViewModel(
        cacheKey: EventIdOrTransactionId,
        outboxMessage: MutableStateFlow<RoomOutboxMessage<*>>?,
        builder: (MatrixClientViewModelContext) -> BaseTimelineElementHolderViewModel,
    ): BaseTimelineElementHolderViewModel {
        elementCache
            ?.takeIf { it.first == cacheKey }
            ?.let {
                return it.second.viewModel
            }
        elementCache?.second?.lifecycle?.destroy()
        val lifecycle = LifecycleRegistry()
        lifecycle.start()
        val context =
            viewModelContext.childContextWithOwnLifecycle(
                cacheKey.eventIdOrNull()?.full ?: cacheKey.transactionIdOrNull() ?: "",
                lifecycle,
            )
        val viewModel = builder(context)
        elementCache = cacheKey to BaseTimelineElementHolderViewModelWrapper(viewModel, lifecycle, outboxMessage)
        return viewModel
    }

    private suspend fun BaseTimelineElementHolderViewModel.awaitLoading() = coroutineScope {
        if (this@awaitLoading is OutboxElementHolderViewModel) launch { isDraft.filterNotNull().first() }
        launch { sender.filterNotNull().first() }
        launch { element.filterNotNull().first() }
    }

    override val usersTyping: StateFlow<String?> =
        matrixClient.room.usersTyping
            .map { map -> map[roomId]?.let { typingInfo(matrixClient, roomId, i18n, it) } }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    override val time: StateFlow<String?> =
        roomFlow
            .map { room ->
                room.lastRelevantEventTimestamp?.let { formatTimestamp(it, clock, timeZone) }
                    ?: matrixClient.room
                        .getState<CreateEventContent>(roomId)
                        .first()
                        ?.originTimestamp
                        ?.let { Instant.fromEpochMilliseconds(it) }
                        ?.let { formatTimestamp(it, clock, timeZone) }
                    ?: ""
            }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    override val isUnread: StateFlow<Boolean?> =
        matrixClient.notification.isUnread(roomId).stateIn(coroutineScope, WhileSubscribed(), null)

    override val notificationCount: StateFlow<String?> =
        matrixClient.notification
            .getCount(roomId)
            .map(::getNotificationDisplayCount)
            .stateIn(coroutineScope, WhileSubscribed(), null)

    override val presence: StateFlow<Presence?> =
        roomPresence.invoke(matrixClient, roomId).stateIn(coroutineScope, WhileSubscribed(), null)

    override val isLoaded: StateFlow<Boolean> =
        combine(roomName, isInvite, lastMessage) { roomName, isInvite, lastMessage ->
                roomName != null && isInvite != null && lastMessage != null
            }
            .stateIn(coroutineScope, WhileSubscribed(), false)

    override val rejectInvitationInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override fun unknock() {
        coroutineScope.launch {
            if (!matrixClient.syncState.value.hasConnection()) {
                log.debug { "try to reject room invitation while not connected" }
                error.value = i18n.roomListKnockOffline()
                return@launch
            }

            leaveRoom(matrixClient, roomId, forget = false)
                .onSuccess { log.info { "successfully rejected invitation" } }
                .onFailure {
                    log.error(it) { "Cannot reject invitation" }
                    error.value = i18n.roomListKnockError()
                }
        }
    }

    override fun acceptInvitation() {
        coroutineScope.launch {
            if (!matrixClient.syncState.value.hasConnection()) {
                log.debug { "try to join room while not connected" }
                error.value = i18n.roomListInvitationOffline()
            } else {
                log.debug { "try to join room $roomId" }
                matrixClient.api.room
                    .joinRoom(roomId)
                    .fold(
                        onSuccess = { onRoomSelected() },
                        onFailure = {
                            log.error(it) { "Cannot join room." }
                            error.value = i18n.roomListInvitationError()
                        },
                    )
            }
        }
    }

    override fun rejectInvitation() {
        coroutineScope.launch {
            rejectInvitationInProgress.value = true
            rejectInvitationSuspend(
                onSuccess = { rejectInvitationInProgress.value = false },
                onFailure = { rejectInvitationInProgress.value = false },
            )
        }
    }

    override fun rejectInvitationAndBlockInviter() {
        coroutineScope.launch {
            log.debug { "Rejecting the invitation to $roomId and block inviter" }
            roomInviter.getInviter(matrixClient, roomId)?.let { inviter ->
                log.debug { "Inviter to block: ${inviter.full}" }
                rejectInvitationInProgress.value = true
                userBlocking.blockUser(
                    matrixClient = matrixClient,
                    userToBlock = inviter,
                    onSuccess = {
                        log.debug { "Blocked user $inviter" }
                        rejectInvitationSuspend(
                            onSuccess = { rejectInvitationInProgress.value = false },
                            onFailure = { rejectInvitationInProgress.value = false },
                        )
                    },
                    onFailure = {
                        log.error { "Cannot block user $inviter" }
                        error.value = i18n.blockUserError(inviter.full)
                        rejectInvitationInProgress.value = false
                    },
                )
            }
        }
    }

    override fun leaveRoom() {
        coroutineScope.launch {
            if (!matrixClient.syncState.value.hasConnection()) {
                error.value = i18n.settingsRoomLeaveRoomErrorOffline()
                return@launch
            }

            leaveRoom(matrixClient, roomId, forget = false)
                .onSuccess { log.info { "successfully left room" } }
                .onFailure {
                    if (it is CancellationException) throw it
                    log.error(it) { "cannot leave room $roomId" }
                    val groupOrChat =
                        if (isDirect.value == true) i18n.eventChangeChatGenitive() else i18n.eventChangeGroupGenitive()
                    error.value = i18n.settingsRoomLeaveRoomError(groupOrChat)
                }
        }
    }

    override fun forgetRoom() {
        coroutineScope.launch {
            if (!matrixClient.syncState.value.hasConnection()) {
                error.value = i18n.forgetRoomErrorOffline()
                return@launch
            }

            leaveRoom(matrixClient, roomId)
                .onSuccess { log.info { "successfully forgot room" } }
                .onFailure { log.error(it) { "failed to forget room" } }
            onRoomClose()
        }
    }

    override fun clearError() {
        error.value = null
    }

    private val markReadAndUnreadMock = Mutex()

    override fun markUnread() {
        coroutineScope.launch {
            markReadAndUnreadMock.withLock {
                if (
                    matrixClient.room.getAccountData(roomId, MarkedUnreadEventContent::class).firstOrNull()?.unread !=
                        true
                ) {
                    matrixClient.api.room
                        .setAccountData(MarkedUnreadEventContent(true), roomId, userId)
                        .fold(
                            onSuccess = { log.info { "Marked room $roomId as unread" } },
                            onFailure = { log.error(it) { "Couldn't mark room $roomId as unread" } },
                        )
                }
            }
        }
    }

    private val readMarkerIsPublic =
        get<MatrixMessengerSettingsHolder>()[userId].map { it?.base?.readMarkerIsPublic == true }

    override fun markRead() {
        coroutineScope.launch {
            markReadAndUnreadMock.withLock {
                launch {
                    if (
                        matrixClient.room
                            .getAccountData(roomId, MarkedUnreadEventContent::class)
                            .firstOrNull()
                            ?.unread == true
                    ) {
                        matrixClient.api.room
                            .setAccountData(MarkedUnreadEventContent(false), roomId, userId)
                            .fold(
                                onSuccess = { log.info { "Marked room $roomId as read" } },
                                onFailure = { log.error(it) { "Couldn't mark room $roomId as read" } },
                            )
                    } else {
                        log.debug { "Not setting room $roomId as not unread, since it already has that state" }
                    }
                }
                launch {
                    val lastTimelineEvent = matrixClient.room.getById(roomId).firstOrNull()?.lastEventId
                    val ownReceipts =
                        matrixClient.user
                            .getReceiptsById(roomId, matrixClient.userId)
                            .first()
                            ?.receipts
                            ?.run {
                                setOfNotNull(get(ReceiptType.Read)?.eventId, get(ReceiptType.PrivateRead)?.eventId)
                            }
                            .orEmpty()
                    if (lastTimelineEvent != null && ownReceipts.contains(lastTimelineEvent).not()) {
                        matrixClient.api.room
                            .setReadMarkers(
                                roomId = roomId,
                                read = if (readMarkerIsPublic.firstOrNull() == true) lastTimelineEvent else null,
                                fullyRead = lastTimelineEvent,
                                privateRead = lastTimelineEvent,
                            )
                            .onFailure {
                                log.error(it) { "cannot set read marker for event $lastTimelineEvent in $roomId" }
                            }
                            .onSuccess {
                                log.debug { "successfully set read marker for message: $lastTimelineEvent in $roomId" }
                            }
                    } else {
                        log.debug { "Not setting last event of room $roomId as read since it already has that state" }
                    }
                }
            }
        }
    }

    private suspend fun rejectInvitationSuspend(
        onSuccess: suspend () -> Unit = {},
        onFailure: (Throwable) -> Unit = {},
    ) {
        if (matrixClient.syncState.value == SyncState.ERROR) {
            log.debug { "Try to reject room invitation while not connected" }
            error.value = i18n.roomListInvitationOffline()
            onFailure(IllegalStateException("Sync failed, cannot reject invitation while not connected"))
            return
        }
        leaveRoom(matrixClient, roomId)
            .onSuccess {
                log.info { "Successfully rejected invitation" }
                onSuccess()
            }
            .onFailure {
                log.error(it) { "Failed to reject invitation" }
                error.value = i18n.roomListInvitationError()
                onFailure(it)
            }
    }

    private fun getDraftMessageContent(draft: RoomOutboxMessage<*>?): String? {
        return when (draft?.content) {
            is TextBased.Text -> {
                val content = (draft.content as TextBased.Text).body
                val relatesTo = draft.content.relatesTo
                if (relatesTo is RelatesTo.Replace) {
                    (relatesTo.newContent as? TextBased.Text)?.body?.ifEmpty { null }
                } else {
                    content.ifEmpty { null }
                }
            }

            is FileBased.Audio -> {
                i18n.audioDraftMessage()
            }

            else -> null
        }
    }

    private fun timelineEventTypeDescription(event: TimelineEvent): String =
        event.content?.getOrNull().let { content ->
            when (content) {
                is StickerEventContent -> i18n.roomListContentSticker()
                is FileBased.Image -> i18n.roomListContentImage()
                is FileBased.Video -> i18n.roomListContentVideo()
                is FileBased.Audio -> i18n.roomListContentAudio()
                is FileBased.File -> i18n.roomListContentFile()
                is VerificationRequest -> i18n.roomListContentVerificationRequest(content.to.toString())
                is VerificationDoneEventContent -> i18n.roomListContentVerificationCompleted()
                is VerificationCancelEventContent -> i18n.roomListContentVerificationCancelled()
                is VerificationStep -> i18n.roomListContentVerificationInProgress()
                is TextBased,
                is Location,
                is Unknown -> content.bodyWithoutFallback

                else -> ""
            }
        }
}

class PreviewRoomListElementViewModel1 : RoomListElementViewModel {
    @Suppress("DEPRECATION") // TODO: Adjust this for Room version 12 eventually
    private val roomId1 = RoomId("1")
    override val account: UserId = UserId("user", "server")
    override val roomId: RoomId = roomId1
    override val isLoaded: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val error: MutableStateFlow<String?> = MutableStateFlow(null)
    override val isDirect: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val isLeave: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isInvite: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isKnock: StateFlow<Boolean?> = MutableStateFlow(false)
    override val inviterUserInfo: StateFlow<UserInfoElement?> = MutableStateFlow(null)
    override val isEncrypted: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val isPublic: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    @TrixnityMessengerCallApi override val hasRunningCall: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val roomName: MutableStateFlow<String?> = MutableStateFlow("Benedict")
    override val roomImageInitials: MutableStateFlow<String?> = MutableStateFlow("B")
    override val roomImage: MutableStateFlow<ByteArray?> = MutableStateFlow(null)
    @Deprecated(
        "Deprecated due to the addition of lastEventViewModel, allowing for flexible last message calculation depending on the event"
    )
    override val lastMessage: MutableStateFlow<String?> = MutableStateFlow("Gute Entscheidung!")
    override val usersTyping: MutableStateFlow<String?> = MutableStateFlow(null)
    override val time: MutableStateFlow<String?> = MutableStateFlow("20:46")
    override val isUnread: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val notificationCount: MutableStateFlow<String?> = MutableStateFlow("99+")
    override val presence: MutableStateFlow<Presence?> = MutableStateFlow(Presence.ONLINE)
    override val accountColor: StateFlow<Long?> = MutableStateFlow(null)
    override val rejectInvitationInProgress: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastEventViewModel: StateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(null)

    override fun unknock() {}

    override fun acceptInvitation() {}

    override fun rejectInvitation() {}

    override fun leaveRoom() {}

    override fun forgetRoom() {}

    override fun rejectInvitationAndBlockInviter() {}

    override fun clearError() {}

    override fun markUnread() {}

    override fun markRead() {}
}

class PreviewRoomListElementViewModel2 : RoomListElementViewModel {
    @Suppress("DEPRECATION") // TODO: Adjust this for Room version 12 eventually
    private val roomId2 = RoomId("2")
    override val account: UserId = UserId("0", "server")
    override val roomId: RoomId = roomId2
    override val isLoaded: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val error: MutableStateFlow<String?> = MutableStateFlow(null)
    override val isDirect: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isLeave: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isInvite: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isKnock: StateFlow<Boolean?> = MutableStateFlow(false)
    override val isEncrypted: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val inviterUserInfo: StateFlow<UserInfoElement?> = MutableStateFlow(null)
    override val isPublic: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    @TrixnityMessengerCallApi override val hasRunningCall: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val roomName: MutableStateFlow<String?> = MutableStateFlow("Allgemein")
    override val roomImageInitials: MutableStateFlow<String?> = MutableStateFlow("A")
    override val roomImage: MutableStateFlow<ByteArray?> = MutableStateFlow(null)
    @Deprecated(
        "Deprecated due to the addition of lastEventViewModel, allowing for flexible last message calculation depending on the event"
    )
    override val lastMessage: MutableStateFlow<String?> =
        MutableStateFlow(
            "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
        )
    override val usersTyping: MutableStateFlow<String?> = MutableStateFlow("Martin schreibt...")
    override val time: MutableStateFlow<String?> = MutableStateFlow("24.12.19")
    override val isUnread: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val notificationCount: MutableStateFlow<String?> = MutableStateFlow("2")
    override val presence: MutableStateFlow<Presence?> = MutableStateFlow(Presence.ONLINE)
    override val accountColor: StateFlow<Long?> = MutableStateFlow(null)
    override val rejectInvitationInProgress: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastEventViewModel: StateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(null)

    override fun unknock() {}

    override fun acceptInvitation() {}

    override fun rejectInvitation() {}

    override fun leaveRoom() {}

    override fun forgetRoom() {}

    override fun rejectInvitationAndBlockInviter() {}

    override fun clearError() {}

    override fun markUnread() {}

    override fun markRead() {}
}

class PreviewRoomListElementViewModel3 : RoomListElementViewModel {
    @Suppress("DEPRECATION") // TODO: Adjust this for Room version 12 eventually
    private val roomId3 = RoomId("3")
    override val account: UserId = UserId("1", "server")
    override val roomId: RoomId = roomId3
    override val isLoaded: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val error: MutableStateFlow<String?> = MutableStateFlow(null)
    override val isDirect: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val isLeave: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isInvite: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isKnock: StateFlow<Boolean?> = MutableStateFlow(false)
    override val isEncrypted: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val isPublic: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    @TrixnityMessengerCallApi override val hasRunningCall: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val inviterUserInfo: StateFlow<UserInfoElement?> = MutableStateFlow(null)
    override val roomName: MutableStateFlow<String?> = MutableStateFlow("Martin")
    override val roomImageInitials: MutableStateFlow<String?> = MutableStateFlow("M")
    override val roomImage: MutableStateFlow<ByteArray?> = MutableStateFlow(previewImageByteArray())
    @Deprecated(
        "Deprecated due to the addition of lastEventViewModel, allowing for flexible last message calculation depending on the event"
    )
    override val lastMessage: MutableStateFlow<String?> =
        MutableStateFlow(
            "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
        )
    override val usersTyping: MutableStateFlow<String?> = MutableStateFlow(null)
    override val time: MutableStateFlow<String?> = MutableStateFlow("12.12.19")
    override val isUnread: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val notificationCount: MutableStateFlow<String?> = MutableStateFlow(null)
    override val presence: MutableStateFlow<Presence?> = MutableStateFlow(Presence.ONLINE)
    override val accountColor: StateFlow<Long?> = MutableStateFlow(null)
    override val rejectInvitationInProgress: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastEventViewModel: StateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(null)

    override fun unknock() {}

    override fun acceptInvitation() {}

    override fun rejectInvitation() {}

    override fun leaveRoom() {}

    override fun forgetRoom() {}

    override fun rejectInvitationAndBlockInviter() {}

    override fun clearError() {}

    override fun markUnread() {}

    override fun markRead() {}
}

class PreviewRoomListElementViewModel4 : RoomListElementViewModel {
    @Suppress("DEPRECATION") // TODO: Adjust this for Room version 12 eventually
    private val roomId3 = RoomId("4")
    override val account: UserId = UserId("1", "server")
    override val roomId: RoomId = roomId3
    override val isLoaded: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val error: MutableStateFlow<String?> = MutableStateFlow(null)
    override val isLeave: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isDirect: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val isInvite: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isKnock: StateFlow<Boolean?> = MutableStateFlow(false)
    override val inviterUserInfo: StateFlow<UserInfoElement?> = MutableStateFlow(null)
    override val isEncrypted: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val isPublic: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    @TrixnityMessengerCallApi override val hasRunningCall: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val roomName: MutableStateFlow<String?> = MutableStateFlow("Martin")
    override val roomImageInitials: MutableStateFlow<String?> = MutableStateFlow("M")
    override val roomImage: MutableStateFlow<ByteArray?> = MutableStateFlow(previewImageByteArray())
    @Deprecated(
        "Deprecated due to the addition of lastEventViewModel, allowing for flexible last message calculation depending on the event"
    )
    override val lastMessage: MutableStateFlow<String?> =
        MutableStateFlow(
            "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
        )
    override val usersTyping: MutableStateFlow<String?> = MutableStateFlow(null)
    override val time: MutableStateFlow<String?> = MutableStateFlow("12.12.19")
    override val isUnread: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val notificationCount: MutableStateFlow<String?> = MutableStateFlow(null)
    override val presence: MutableStateFlow<Presence?> = MutableStateFlow(Presence.OFFLINE)
    override val accountColor: StateFlow<Long?> = MutableStateFlow(null)
    override val rejectInvitationInProgress: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastEventViewModel: StateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(null)

    override fun unknock() {}

    override fun acceptInvitation() {}

    override fun rejectInvitation() {}

    override fun leaveRoom() {}

    override fun forgetRoom() {}

    override fun rejectInvitationAndBlockInviter() {}

    override fun clearError() {}

    override fun markUnread() {}

    override fun markRead() {}
}
