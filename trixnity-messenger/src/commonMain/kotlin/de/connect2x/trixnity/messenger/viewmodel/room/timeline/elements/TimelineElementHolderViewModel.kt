package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements

import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.start
import de.connect2x.lognity.api.logger.error
import de.connect2x.trixnity.client.flatten
import de.connect2x.trixnity.client.key
import de.connect2x.trixnity.client.room
import de.connect2x.trixnity.client.room.getTimelineEventReplaceAggregation
import de.connect2x.trixnity.client.room.message.react
import de.connect2x.trixnity.client.room.message.redact
import de.connect2x.trixnity.client.store.RoomOutboxMessage
import de.connect2x.trixnity.client.store.TimelineEvent
import de.connect2x.trixnity.client.store.eventId
import de.connect2x.trixnity.client.store.membership
import de.connect2x.trixnity.client.store.originTimestamp
import de.connect2x.trixnity.client.store.roomId
import de.connect2x.trixnity.client.store.sender
import de.connect2x.trixnity.client.user
import de.connect2x.trixnity.client.user.canSendEvent
import de.connect2x.trixnity.clientserverapi.model.room.GetEvents
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.ClientEvent
import de.connect2x.trixnity.core.model.events.MessageEventContent
import de.connect2x.trixnity.core.model.events.RedactedMessageEventContentImpl
import de.connect2x.trixnity.core.model.events.RedactedRoomEventContent
import de.connect2x.trixnity.core.model.events.RedactedStateEventContentImpl
import de.connect2x.trixnity.core.model.events.RoomEventContent
import de.connect2x.trixnity.core.model.events.m.ReactionEventContent
import de.connect2x.trixnity.core.model.events.m.RelatesTo
import de.connect2x.trixnity.core.model.events.m.RelationType
import de.connect2x.trixnity.core.model.events.m.room.Membership
import de.connect2x.trixnity.core.model.events.m.room.RedactionEventContent
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.TextBased
import de.connect2x.trixnity.core.serialization.events.EventContentSerializerMappings
import de.connect2x.trixnity.crypto.key.DeviceTrustLevel
import de.connect2x.trixnity.crypto.key.EventTrustLevel
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.i18n.getErrorMessage
import de.connect2x.trixnity.messenger.util.html.HtmlNode
import de.connect2x.trixnity.messenger.util.html.HtmlVisitor
import de.connect2x.trixnity.messenger.viewmodel.MatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.UserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.i18n
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.EventIdOrTransactionId.Companion.EventIdOrTransactionId
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.EventIdOrTransactionId.TransactionId
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.isRedactionFor
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.isReplacementFor
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.whileSubscribedWithTimeout
import de.connect2x.trixnity.messenger.viewmodel.toUserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.util.EventReactions
import de.connect2x.trixnity.messenger.viewmodel.util.GetEventReactions
import de.connect2x.trixnity.messenger.viewmodel.util.GetEventReaders
import de.connect2x.trixnity.messenger.viewmodel.util.Initials
import de.connect2x.trixnity.messenger.viewmodel.util.IsOneToOneRoom
import de.connect2x.trixnity.messenger.viewmodel.util.formatDate
import de.connect2x.trixnity.messenger.viewmodel.util.formatTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted.Companion.Eagerly
import kotlinx.coroutines.flow.SharingStarted.Companion.Lazily
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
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

interface TimelineElementHolderViewModelFactory {
    fun create(
        viewModelContext: MatrixClientViewModelContext,
        key: String,
        timelineEventFlow: Flow<TimelineEvent>,
        roomId: RoomId,
        eventId: EventId,
        sender: UserId,
        formattedDate: String,
        formattedTime: String,
        showUnreadMarker: Flow<Boolean>,
        showLoadingIndicatorBefore: Flow<Boolean>,
        showLoadingIndicatorAfter: Flow<Boolean>,
        ignoreReplacedEvents: Boolean,
        getReceipts: (RoomId) -> Flow<Map<EventId, Set<UserId>>>,
        onMessageReplace: (RoomId, EventId) -> Unit,
        onMessageReply: (RoomId, EventId) -> Unit,
        onMessageReport: (RoomId, EventId) -> Unit,
        onOpenMention: OpenMentionCallback,
        onOpenMetadata: (eventId: EventId) -> Unit,
        jumpTo: (roomId: RoomId, eventId: EventId) -> Unit,
    ): TimelineElementHolderViewModel =
        TimelineElementHolderViewModelImpl(
            viewModelContext = viewModelContext,
            key = key,
            timelineEventFlow = timelineEventFlow,
            roomId = roomId,
            eventId = eventId,
            senderUserId = sender,
            formattedDate = formattedDate,
            formattedTime = formattedTime,
            showUnreadMarker = showUnreadMarker,
            showLoadingIndicatorBefore = showLoadingIndicatorBefore,
            showLoadingIndicatorAfter = showLoadingIndicatorAfter,
            ignoreReplacedEvents = ignoreReplacedEvents,
            getReceipts = getReceipts,
            onMessageReplace = onMessageReplace,
            onMessageReply = onMessageReply,
            onMessageReport = onMessageReport,
            onOpenMention = onOpenMention,
            onOpenMetadata = onOpenMetadata,
            jumpTo = jumpTo,
        )

    companion object : TimelineElementHolderViewModelFactory
}

interface TimelineElementHolderViewModel : BaseTimelineElementHolderViewModel {
    val roomId: RoomId
    val eventId: EventId

    val showUnreadMarker: StateFlow<Boolean>
    val showLoadingIndicatorBefore: StateFlow<Boolean>
    val showLoadingIndicatorAfter: StateFlow<Boolean>

    val isRead: StateFlow<Boolean?>
    val readers: StateFlow<List<UserInfoElement>?>

    val reactions: StateFlow<EventReactions?>
    val canBeReactedTo: StateFlow<Boolean>

    val isReplaced: StateFlow<Boolean>

    val canBeEdited: StateFlow<Boolean>
    val canBeRedacted: StateFlow<Boolean>
    val canBeRepliedTo: StateFlow<Boolean>
    val canBeReported: StateFlow<Boolean>

    @Deprecated("when supported by the homeserver, redactions are applied immediately")
    val redactionInProgress: StateFlow<Boolean>
    val redactionError: StateFlow<String?>
    val showRedactionWarning: StateFlow<Boolean>

    val highlight: StateFlow<Boolean>

    val trustState: StateFlow<TrustState?>

    fun replace()

    fun endReplace()

    fun redact()

    fun acceptRedactionWarning()

    fun cancelRedactionWarning()

    fun reply()

    fun endReply()

    fun report()

    fun addReaction(reaction: String)

    fun removeReaction(reaction: String)

    fun openTimelineElementMetadata()

    sealed interface TrustState {

        data object Neutral : TrustState

        data object Backup : TrustState

        data class Shared(val senders: List<UserInfoElement>) : TrustState

        data class Warning(val message: String, val senders: List<UserInfoElement>? = null) : TrustState
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TimelineElementHolderViewModelImpl(
    viewModelContext: MatrixClientViewModelContext,
    override val key: String,
    timelineEventFlow: Flow<TimelineEvent>,
    override val roomId: RoomId,
    override val eventId: EventId,
    private val senderUserId: UserId,
    override val formattedDate: String,
    override val formattedTime: String,
    showUnreadMarker: Flow<Boolean>,
    showLoadingIndicatorBefore: Flow<Boolean>,
    showLoadingIndicatorAfter: Flow<Boolean>,
    private val ignoreReplacedEvents: Boolean,
    private val getReceipts: (RoomId) -> Flow<Map<EventId, Set<UserId>>>,
    private val onMessageReplace: (RoomId, EventId) -> Unit,
    private val onMessageReply: (RoomId, EventId) -> Unit,
    private val onMessageReport: (RoomId, EventId) -> Unit,
    private val onOpenMention: OpenMentionCallback,
    private val onOpenMetadata: (eventId: EventId) -> Unit,
    private val jumpTo: (roomId: RoomId, eventId: EventId) -> Unit,
) : TimelineElementHolderViewModel, MatrixClientViewModelContext by viewModelContext {
    private val timelineEventFlow = timelineEventFlow.shareIn(coroutineScope, whileSubscribedWithTimeout, replay = 1)
    private val timelineElementViewModelFactorySelector: TimelineElementViewModelFactorySelector = get()
    private val timelineElementHolderViewModelFactory: TimelineElementHolderViewModelFactory = get()
    private val config: MatrixMessengerConfiguration = get()
    private val timeZone: TimeZone = get()
    private val initials: Initials = get()

    private val elementCache: MutableStateFlow<TimelineElementViewModelWrapper?> = MutableStateFlow(null)
    private val repliedElementCache: MutableStateFlow<RepliedTimelineElementViewModelWrapper?> = MutableStateFlow(null)
    private val editInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val replyToInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)

    init {
        if (get<MatrixMessengerConfiguration>().features.enableMessageDrafts) {
            coroutineScope.launch {
                val relatesTo = matrixClient.room.getDraftMessage(roomId).first()?.content?.relatesTo
                if (relatesTo?.eventId == eventId) {
                    when (relatesTo.relationType) {
                        is RelationType.Replace -> editInProgress.value = true
                        is RelationType.Reply -> replyToInProgress.value = true
                        else -> {}
                    }
                }
            }
        }
    }

    @Deprecated("when supported by the homeserver, redactions are applied immediately")
    override val redactionInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val redactionError: MutableStateFlow<String?> = MutableStateFlow(null)
    private val redactionWarningEnabled =
        get<MatrixMessengerSettingsHolder>()[userId]
            .map { it?.base?.redactionWarningIsEnabled ?: true }
            .stateIn(coroutineScope, Eagerly, true)
    private val _showRedactionWarning = MutableStateFlow(false)
    override val showRedactionWarning: StateFlow<Boolean> = _showRedactionWarning.asStateFlow()

    private val previousSupportedTimelineEvent =
        timelineElementViewModelFactorySelector
            .nextSupportedTimelineEvent(
                matrixClient.room.getTimelineEvents(roomId, eventId, GetEvents.Direction.BACKWARDS).drop(1)
            )
            .shareIn(coroutineScope, WhileSubscribed(), replay = 1)

    private val nextSupportedTimelineEvent =
        timelineElementViewModelFactorySelector
            .nextSupportedTimelineEvent(
                matrixClient.room.getTimelineEvents(roomId, eventId, GetEvents.Direction.FORWARDS).drop(1)
            )
            .shareIn(coroutineScope, WhileSubscribed(), replay = 1)

    override val showUnreadMarker: StateFlow<Boolean> =
        showUnreadMarker
            .flatMapLatest { showUnreadMarker ->
                if (showUnreadMarker) {
                    log.trace { "start compute unread marker at $eventId" }
                    nextSupportedTimelineEvent.filterNotNull().map { it.sender != userId }
                } else {
                    flowOf(false)
                }
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    @OptIn(FlowPreview::class)
    override val showLoadingIndicatorBefore =
        showLoadingIndicatorBefore
            .debounce { if (it) 1.seconds else Duration.ZERO } // prevent indicator on fast loading
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    @OptIn(FlowPreview::class)
    override val showLoadingIndicatorAfter =
        showLoadingIndicatorAfter
            .debounce { if (it) 1.seconds else Duration.ZERO } // prevent indicator on fast loading
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    private val outboxElementIfReplacedOrRedacted: SharedFlow<RoomOutboxMessage<*>?> =
        timelineEventFlow
            .flatMapLatest { timelineEvent ->
                val redactionEventId =
                    if (timelineEvent.event.content is RedactedRoomEventContent)
                        timelineEvent.event.unsigned?.redactedBecause?.id
                    else null
                when {
                    redactionEventId != null -> flowOf(null)
                    else ->
                        matrixClient.room.getOutbox(roomId).flatten().map { outbox ->
                            outbox.reversed().firstOrNull {
                                it.isRedactionFor(roomId, eventId) ||
                                    ignoreReplacedEvents && it.isReplacementFor(roomId, eventId)
                            }
                        }
                }
            }
            .shareIn(coroutineScope, WhileSubscribed(), replay = 1)

    private val newContentIfReplacedOrRedacted: SharedFlow<RoomEventContent?> =
        combine(timelineEventFlow, outboxElementIfReplacedOrRedacted) { timelineEvent, newContent ->
                if (newContent?.content is RedactionEventContent) {
                    val messageType =
                        matrixClient.di
                            .get<EventContentSerializerMappings>()
                            .message
                            .find { it.kClass.isInstance(timelineEvent.event.content) }
                            ?.type
                    if (messageType != null) {
                        return@combine RedactedMessageEventContentImpl(messageType)
                    }
                    val stateType =
                        matrixClient.di
                            .get<EventContentSerializerMappings>()
                            .state
                            .find { it.kClass.isInstance(timelineEvent.event.content) }
                            ?.type
                    if (stateType != null) {
                        return@combine RedactedStateEventContentImpl(stateType)
                    }
                    log.warn { "timeline event type for ${timelineEvent.event.content::class} not found" }
                    null
                } else {
                    (newContent?.content?.relatesTo as? RelatesTo.Replace)?.newContent
                }
            }
            .shareIn(coroutineScope, WhileSubscribed(), replay = 1)

    override val sendError =
        outboxElementIfReplacedOrRedacted
            .filterNotNull()
            .map { outboxElement -> outboxElement.sendError?.getErrorMessage(i18n) }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    override val isReplaced: StateFlow<Boolean> =
        combine(
                newContentIfReplacedOrRedacted,
                matrixClient.room.getTimelineEventReplaceAggregation(roomId, eventId),
            ) { newContentIfReplaced, replaceAggregation ->
                newContentIfReplaced != null && newContentIfReplaced !is RedactedRoomEventContent ||
                    replaceAggregation.replacedBy != null
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    override val canBeReactedTo: StateFlow<Boolean> =
        combine(timelineEventFlow, matrixClient.user.canSendEvent<ReactionEventContent>(roomId)) {
                timelineEvent,
                canSendReactEvent ->
                timelineEvent.content?.getOrNull() !is RedactedRoomEventContent && canSendReactEvent
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    override val canBeRepliedTo: StateFlow<Boolean> =
        matrixClient.user
            .canSendEvent<RoomMessageEventContent>(roomId)
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)
    override val canBeReported: StateFlow<Boolean> =
        matrixClient.user
            .getById(roomId, userId = matrixClient.userId)
            .map { it?.membership == Membership.JOIN }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    override val highlight: StateFlow<Boolean> =
        combine(editInProgress, replyToInProgress) { editInProgress, replyToInProgress ->
                editInProgress || replyToInProgress
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    private data class TimelineElementViewModelWrapper(
        val viewModel: TimelineElementViewModel<*>,
        val lifecycle: LifecycleRegistry,
    )

    override val element =
        combine(
                timelineEventFlow
                    .transformLatest {
                        if (it.content == null) {
                            delay(500.milliseconds)
                        }
                        emit(it)
                    }
                    .distinctUntilChangedBy { it.content },
                newContentIfReplacedOrRedacted.distinctUntilChanged(),
            ) { timelineEvent, newContent ->
                val currentElement = elementCache.value
                currentElement?.lifecycle?.destroy()

                log.trace { "compute element (timelineEvent=$timelineEvent, newContent=$newContent)" }
                val content =
                    when {
                        timelineEvent.event.content is RedactedRoomEventContent -> timelineEvent.content
                        newContent != null -> Result.success(newContent)
                        else ->
                            timelineEvent.content?.map { content ->
                                val relatesTo = (content as? MessageEventContent)?.relatesTo
                                if (!ignoreReplacedEvents && relatesTo is RelatesTo.Replace) {
                                    val replacement = relatesTo.newContent
                                    if (replacement != null) return@map replacement
                                }
                                content
                            }
                    }

                val lifecycle = LifecycleRegistry()
                lifecycle.start()
                timelineElementViewModelFactorySelector
                    .create(
                        childContextWithOwnLifecycle(eventId.full, lifecycle),
                        timelineEvent.event.content,
                        content,
                        roomId,
                        EventIdOrTransactionId(eventId),
                        onOpenMention,
                        ignoreReplacedEvents,
                    )
                    .also { elementCache.value = TimelineElementViewModelWrapper(it, lifecycle) }
            }
            .stateIn(coroutineScope, Eagerly, null)

    override val isReply: StateFlow<Boolean?> =
        flow {
                val eventContent = timelineEventFlow.first().event.content
                if (eventContent !is MessageEventContent) {
                    emit(false)
                    return@flow
                }
                val repliedEventId = eventContent.relatesTo?.replyTo?.eventId
                if (repliedEventId == null) emit(false) else emit(true)
            }
            .stateIn(coroutineScope, Lazily, null)

    private data class RepliedTimelineElementViewModelWrapper(
        val viewModel: TimelineElementHolderViewModel,
        val lifecycle: LifecycleRegistry,
    )

    override val repliedElement =
        timelineEventFlow
            .map { timelineEvent ->
                val currentElement = repliedElementCache.value
                currentElement?.lifecycle?.destroy()

                val eventContent = timelineEvent.event.content
                if (eventContent !is MessageEventContent) return@map null
                val repliedEventId =
                    eventContent.relatesTo?.replyTo?.eventId
                        ?: return@map null // Emit nothing if replied element can't be resolved.
                val repliedTimelineEventFlow =
                    matrixClient.room.getTimelineEvent(roomId, repliedEventId).filterNotNull()
                val repliedTimelineEvent = repliedTimelineEventFlow.first()

                val lifecycle = LifecycleRegistry()
                lifecycle.start()

                timelineElementHolderViewModelFactory
                    .create(
                        viewModelContext = childContextWithOwnLifecycle(repliedEventId.full, lifecycle),
                        key = "replied-element",
                        timelineEventFlow = repliedTimelineEventFlow,
                        roomId = repliedTimelineEvent.roomId,
                        eventId = repliedEventId,
                        sender = repliedTimelineEvent.sender,
                        formattedDate =
                            formatDate(
                                Instant.fromEpochMilliseconds(repliedTimelineEvent.originTimestamp)
                                    .toLocalDateTime(timeZone)
                            ),
                        formattedTime =
                            formatTime(
                                Instant.fromEpochMilliseconds(repliedTimelineEvent.originTimestamp)
                                    .toLocalDateTime(timeZone)
                            ),
                        showLoadingIndicatorBefore = flowOf(false),
                        showLoadingIndicatorAfter = flowOf(false),
                        showUnreadMarker = flowOf(false),
                        ignoreReplacedEvents = true,
                        getReceipts = getReceipts,
                        onMessageReplace = { _, _ -> },
                        onMessageReply = { _, _ -> },
                        onMessageReport = { _, _ -> },
                        onOpenMention = { _, _ -> },
                        onOpenMetadata = {},
                        jumpTo = jumpTo,
                    )
                    .also { repliedElementCache.value = RepliedTimelineElementViewModelWrapper(it, lifecycle) }
            }
            .stateIn(coroutineScope, Lazily, null)

    override val isFirstInUserSequence: StateFlow<Boolean?> =
        previousSupportedTimelineEvent
            .map { timelineEvent ->
                timelineEvent?.sender != senderUserId || timelineEvent.event is ClientEvent.RoomEvent.StateEvent
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    // TODO: images are loaded for each holder into memory! This should be fixed.
    override val sender: StateFlow<UserInfoElement?> =
        matrixClient.user
            .getById(roomId, senderUserId)
            .map { user ->
                user.toUserInfoElement(
                    coroutineScope,
                    matrixClient,
                    initials,
                    senderUserId,
                    config.downloadLimits.thumbnail,
                )
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    private val isOneToOneRoom =
        get<IsOneToOneRoom>()(matrixClient, roomId).shareIn(coroutineScope, whileSubscribedWithTimeout, replay = 1)

    private val previousEventIsStateOrNotBySender =
        previousSupportedTimelineEvent
            .map { event -> event?.sender != senderUserId || event.event is ClientEvent.RoomEvent.StateEvent }
            .shareIn(coroutineScope, whileSubscribedWithTimeout, replay = 1)

    override val isByMe: Boolean = senderUserId == userId

    override val showSender: StateFlow<Boolean?> =
        combine(isOneToOneRoom, previousEventIsStateOrNotBySender) { is1on1Room, previousEventIsStateOrNotBySender ->
                !is1on1Room && previousEventIsStateOrNotBySender && !isByMe
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    override val showBigGapBefore: StateFlow<Boolean?> =
        previousSupportedTimelineEvent
            .map { timelineEvent ->
                when {
                    timelineEvent?.sender != senderUserId -> true
                    else -> {
                        val previousTimestamp = Instant.fromEpochMilliseconds(timelineEvent.originTimestamp)
                        val thisTimestamp = Instant.fromEpochMilliseconds(timelineEventFlow.first().originTimestamp)
                        thisTimestamp - previousTimestamp > config.showBigGapBeforeThreshold
                    }
                }
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    private val lastReplaceOrRedaction =
        timelineEventFlow
            .flatMapLatest { timelineEvent ->
                val redactionEventId =
                    if (timelineEvent.event.content is RedactedRoomEventContent)
                        timelineEvent.event.unsigned?.redactedBecause?.id
                    else null
                when {
                    redactionEventId != null -> flowOf(redactionEventId)
                    !ignoreReplacedEvents -> flowOf(null)
                    else -> matrixClient.room.getTimelineEventReplaceAggregation(roomId, eventId).map { it.replacedBy }
                }
            }
            .shareIn(coroutineScope, WhileSubscribed(), replay = 1)

    private val getEventReaders = get<GetEventReaders>()

    override val readers =
        lastReplaceOrRedaction
            .flatMapLatest {
                getEventReaders.isReadBy(
                    matrixClient = matrixClient,
                    roomId = roomId,
                    eventId = it ?: eventId,
                    sender = senderUserId,
                    getReceipts = getReceipts,
                    initials = initials,
                    maxMediaSizeInMemory = config.downloadLimits.thumbnail,
                )
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    private val getEventReactions = get<GetEventReactions>()
    override val reactions =
        getEventReactions(
                matrixClient = matrixClient,
                roomId = roomId,
                eventId = eventId,
                initials = initials,
                maxMediaSizeInMemory = config.downloadLimits.thumbnail,
            )
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    override val canBeEdited: StateFlow<Boolean> =
        timelineEventFlow
            .map { it.event.sender == matrixClient.userId && it.content?.getOrNull() is TextBased }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    override val canBeRedacted: StateFlow<Boolean> =
        channelFlow {
                timelineEventFlow
                    .flatMapLatest { timelineEvent ->
                        matrixClient.user.canRedactEvent(timelineEvent.roomId, timelineEvent.eventId)
                    }
                    .collectLatest { send(it) }
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, false)

    override val isRead: StateFlow<Boolean> =
        lastReplaceOrRedaction
            .flatMapLatest {
                getEventReaders.isRead(
                    matrixClient = matrixClient,
                    roomId = roomId,
                    eventId = it ?: eventId,
                    sender = senderUserId,
                    getReceipts = getReceipts,
                )
            }
            .stateIn(coroutineScope, Lazily, false) // Lazily to not unnecessary recompute

    override val isSent: StateFlow<Boolean> =
        outboxElementIfReplacedOrRedacted
            .map { it == null || it.sentAt != null }
            .stateIn(coroutineScope, WhileSubscribed(), true)

    override val trustState: StateFlow<TrustState?> =
        combine(
                matrixClient.room.getById(roomId).map { it?.encrypted == true }.distinctUntilChanged(),
                timelineEventFlow.map { it.event.content is RedactedRoomEventContent }.distinctUntilChanged(),
            ) { isRoomEncrypted, isRedacted ->
                isRoomEncrypted to isRedacted
            }
            .flatMapLatest { (isRoomEncrypted, isRedacted) ->
                when {
                    isRedacted || isRoomEncrypted.not() -> flowOf(TrustState.Neutral)
                    isRoomEncrypted -> {
                        val trustLevel =
                            if (ignoreReplacedEvents)
                                matrixClient.room
                                    .getTimelineEventReplaceAggregation(roomId, eventId)
                                    .map { it.replacedBy }
                                    .flatMapLatest { replacedBy ->
                                        matrixClient.key.getTrustLevel(roomId, replacedBy ?: eventId)
                                    }
                            else matrixClient.key.getTrustLevel(roomId, eventId)
                        trustLevel.flatMapLatest { it.resolveTrustState() }
                    }

                    else -> flowOf(null)
                }
            }
            .stateIn(coroutineScope, WhileSubscribed(), null)

    private fun EventTrustLevel.resolveTrustState(): Flow<TrustState> =
        when (this) {
            EventTrustLevel.Unauthenticated -> flowOf(TrustState.Warning(i18n.timelineElementTrustUnencrypted()))

            is EventTrustLevel.Creator -> flowOf(senderTrustLevel.resolveTrustState() ?: TrustState.Neutral)

            is EventTrustLevel.UnauthenticatedBackup ->
                flowOf(senderTrustLevel.resolveTrustState() ?: TrustState.Backup)

            is EventTrustLevel.Shared -> resolveSharedTrustState()

            EventTrustLevel.Unknown -> flowOf(TrustState.Warning(i18n.timelineElementTrustSenderUnknown()))
        }

    private fun DeviceTrustLevel.resolveTrustState(): TrustState.Warning? =
        when (this) {
            is DeviceTrustLevel.Valid,
            is DeviceTrustLevel.CrossSigned -> null

            DeviceTrustLevel.NotCrossSigned -> TrustState.Warning(i18n.timelineElementTrustSenderNotCrossSigned())
            DeviceTrustLevel.Blocked -> TrustState.Warning(i18n.timelineElementTrustSenderBlocked())
            is DeviceTrustLevel.Invalid,
            DeviceTrustLevel.Unknown -> TrustState.Warning(i18n.timelineElementTrustSenderUnknown())
        }

    private fun EventTrustLevel.Shared.resolveSharedTrustState(): Flow<TrustState> {
        val directUntrusted = senderTrustLevel.resolveTrustState()
        if (directUntrusted != null) return flowOf(directUntrusted)
        if (sharingTrustLevels.isEmpty()) {
            return flowOf(TrustState.Warning(i18n.timelineElementTrustSenderUnknown()))
        }

        val userIds = sharingTrustLevels.keys.map { it.userId }.distinct()
        val highestTrustLevel = sharingTrustLevels.values.maxBy { it.trustRank() }
        return combine(
            userIds.map { sharingUserId ->
                matrixClient.user.getById(roomId, sharingUserId).map { user ->
                    val name = user?.name ?: sharingUserId.full
                    UserInfoElement(userId = sharingUserId, name = name, initials = initials.compute(name))
                }
            }
        ) { senders ->
            highestTrustLevel.resolveSharedTrustState(senders.toList())
        }
    }

    private fun DeviceTrustLevel.resolveSharedTrustState(senders: List<UserInfoElement>): TrustState {
        return when (this) {
            is DeviceTrustLevel.Valid,
            is DeviceTrustLevel.CrossSigned -> TrustState.Shared(senders = senders)

            DeviceTrustLevel.NotCrossSigned ->
                TrustState.Warning(message = i18n.timelineElementTrustSharedNotCrossSigned(), senders = senders)

            DeviceTrustLevel.Blocked ->
                TrustState.Warning(message = i18n.timelineElementTrustSharedBlocked(), senders = senders)

            is DeviceTrustLevel.Invalid,
            DeviceTrustLevel.Unknown ->
                TrustState.Warning(message = i18n.timelineElementTrustSharedUnknown(), senders = senders)
        }
    }

    override fun replace() {
        editInProgress.value = true
        coroutineScope.launch { timelineEventFlow.first().let { onMessageReplace(it.roomId, it.eventId) } }
    }

    override fun endReplace() {
        editInProgress.value = false
    }

    private val redactMutex = Mutex()

    private fun redactElement() {
        coroutineScope.launch {
            redactMutex.withLock {
                timelineEventFlow.first().let { timelineEvent ->
                    if (matrixClient.user.canRedactEvent(timelineEvent.roomId, timelineEvent.eventId).first()) {
                        redactionError.value = null
                        redactEvent(timelineEvent.eventId)
                            ?.fold(
                                onSuccess = { log.debug { "successfully redacted event $eventId" } },
                                onFailure = {
                                    log.error(it) { "could not redact event $eventId" }
                                    redactionError.value = i18n.timelineElementRedactError()
                                },
                            )
                    } else
                        log.warn {
                            "try to redact timeline event $eventId," +
                                " but is no room message or it is not by this user"
                        }
                }
            }
        }
    }

    override fun redact() {
        if (!redactionWarningEnabled.value) {
            redactElement()
        } else {
            log.debug { "Showing redaction warning instead of redacting directly" }
            _showRedactionWarning.value = true
        }
    }

    override fun acceptRedactionWarning() {
        redactElement()
        _showRedactionWarning.value = false
    }

    override fun cancelRedactionWarning() {
        _showRedactionWarning.value = false
    }

    override fun reply() {
        replyToInProgress.value = true
        coroutineScope.launch { onMessageReply(roomId, eventId) }
    }

    override fun endReply() {
        replyToInProgress.value = false
    }

    override fun report() {
        coroutineScope.launch { onMessageReport(roomId, eventId) }
    }

    override fun addReaction(reaction: String) {
        coroutineScope.launch { matrixClient.room.sendMessage(roomId) { react(eventId, reaction) } }
    }

    override fun removeReaction(reaction: String) {
        log.debug { "removing reaction $reaction" }
        coroutineScope.launch {
            when (
                val eventOrTransactionId = reactions.value?.byUser?.get(matrixClient.userId)?.reactions?.get(reaction)
            ) {
                null -> {
                    log.warn { "could not remove reaction, because not present in loaded reactions" }
                }
                is TransactionId -> {
                    log.debug {
                        "reaction $reaction with id $eventOrTransactionId isn't sent yet, removing from outbox"
                    }
                    matrixClient.room.cancelSendMessage(roomId, eventOrTransactionId.transactionId)
                }
                is EventIdOrTransactionId.EventId -> {
                    log.debug { "sending redaction for reaction $reaction with id $eventOrTransactionId" }
                    redactEvent(eventOrTransactionId.eventId)?.onFailure {
                        log.error(it) { "could not redact event ${eventOrTransactionId.eventId}" }
                    }
                }
            }
        }
    }

    private suspend fun redactEvent(eventId: EventId): Result<EventId>? {
        if (
            matrixClient.serverData.value?.versions?.let {
                it.versions.contains("v1.18") || it.unstableFeatures["com.beeper.msc4169"] == true
            } == true
        ) {
            if (
                matrixClient.room.getOutbox(roomId).first().none {
                    val content = it.first()?.content
                    content is RedactionEventContent && content.redacts == eventId
                }
            ) {
                matrixClient.room.sendMessage(roomId) { redact(eventId) }
            } else {
                log.debug { "Already redacted event $eventId." }
            }
            return null
        } else {
            return matrixClient.api.room.redactEvent(roomId, eventId, txnId = Uuid.random().toString())
        }
    }

    override fun openTimelineElementMetadata() {
        onOpenMetadata(this.eventId)
    }

    override fun openSenderProfile() {
        sender.value?.let { onOpenMention(userId, TimelineElementMention.User(it)) }
    }

    override fun jumpTo() {
        jumpTo(roomId, eventId)
    }
}

private fun DeviceTrustLevel.trustRank(): Int =
    when (this) {
        is DeviceTrustLevel.CrossSigned -> if (verified) 5 else 3
        is DeviceTrustLevel.Valid -> if (verified) 4 else 2
        is DeviceTrustLevel.Invalid,
        DeviceTrustLevel.Unknown -> 1
        DeviceTrustLevel.NotCrossSigned -> 0
        DeviceTrustLevel.Blocked -> -1
    }

class PreviewTimelineElementViewModel1 : TimelineElementHolderViewModel {
    override val roomId: RoomId = RoomId("!room")
    override val eventId: EventId = EventId("\$1:localhost")
    override val key: String = eventId.full
    override val isSent: StateFlow<Boolean> = MutableStateFlow(false)
    override val element: MutableStateFlow<TimelineElementViewModel<*>?> =
        MutableStateFlow(
            object : RoomMessageTimelineElementViewModel.TextBased.Text {
                override val body: String = "Hello everyone!"
                override val formattedBody: String = "Hello <b/>everyone!"
                override val formattedBodyContent: HtmlNode.HtmlElement = HtmlVisitor.process(formattedBody)
                override val mentionsInBody: Map<IntRange, MutableStateFlow<TimelineElementMention>> = mapOf()
                override val mentionsInFormattedBody: StateFlow<Map<String, TimelineElementMention?>> =
                    MutableStateFlow(mapOf())
                override val isMentioned: Boolean = false

                override fun openMention(mention: TimelineElementMention) {}

                override suspend fun loadInlineImage(uri: String, width: Int, height: Int): ByteArray? = null
            }
        )
    override val isFirstInUserSequence: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val formattedTime: String = "12:12"
    override val formattedDate: String = "21.11.2024"
    override val isByMe: Boolean = true
    override val sender: MutableStateFlow<UserInfoElement?> = MutableStateFlow(null)
    override val showSender: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val showBigGapBefore: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isReply: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val repliedElement: MutableStateFlow<TimelineElementHolderViewModel?> =
        MutableStateFlow(PreviewTimelineElementViewModel2())
    override val showUnreadMarker: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorBefore: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorAfter: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isRead: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val readers: MutableStateFlow<List<UserInfoElement>> = MutableStateFlow(listOf())
    override val canBeReactedTo: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isReplaced: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val sendError: StateFlow<String?> = MutableStateFlow(null)
    override val canBeEdited: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val canBeRedacted: MutableStateFlow<Boolean> = MutableStateFlow(false)
    @Deprecated("when supported by the homeserver, redactions are applied immediately")
    override val redactionInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val redactionError: MutableStateFlow<String?> = MutableStateFlow(null)
    override val showRedactionWarning: StateFlow<Boolean> = MutableStateFlow(true)
    override val canBeRepliedTo: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val canBeReported: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val reactions: MutableStateFlow<EventReactions> = MutableStateFlow(EventReactions(setOf()))
    override val highlight: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val trustState: MutableStateFlow<TrustState?> = MutableStateFlow(null)

    override fun replace() {}

    override fun endReplace() {}

    override fun redact() {}

    override fun acceptRedactionWarning() {}

    override fun cancelRedactionWarning() {}

    override fun reply() {}

    override fun endReply() {}

    override fun report() {}

    override fun addReaction(reaction: String) {}

    override fun removeReaction(reaction: String) {}

    override fun openTimelineElementMetadata() {}

    override fun openSenderProfile() {}

    override fun jumpTo() {}
}

class PreviewTimelineElementViewModel2 : TimelineElementHolderViewModel {
    override val roomId: RoomId = RoomId("!room")
    override val eventId: EventId = EventId("\$2:localhost")
    override val key: String = eventId.full
    override val isSent: StateFlow<Boolean> = MutableStateFlow(false)
    override val element: MutableStateFlow<TimelineElementViewModel<*>?> =
        MutableStateFlow(
            object : RoomMessageTimelineElementViewModel.TextBased.Text {
                override val body: String = "Hello!"
                override val formattedBody: String = "Hello!"
                override val formattedBodyContent: HtmlNode.HtmlElement = HtmlVisitor.process(formattedBody)
                override val mentionsInBody: Map<IntRange, StateFlow<TimelineElementMention>> = mapOf()
                override val mentionsInFormattedBody: StateFlow<Map<String, TimelineElementMention?>> =
                    MutableStateFlow(mapOf())
                override val isMentioned: Boolean = false

                override fun openMention(mention: TimelineElementMention) {}

                override suspend fun loadInlineImage(uri: String, width: Int, height: Int): ByteArray? = null
            }
        )
    override val isFirstInUserSequence: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val formattedTime: String = "12:24"
    override val formattedDate: String = "21.11.2024"
    override val isByMe: Boolean = false
    override val sender: MutableStateFlow<UserInfoElement?> =
        MutableStateFlow(UserInfoElement(UserId("bob", "server"), "Bob", "B"))
    override val showSender: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val showBigGapBefore: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val repliedElement: MutableStateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(null)
    override val showUnreadMarker: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorBefore: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorAfter: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isRead: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val readers: MutableStateFlow<List<UserInfoElement>> = MutableStateFlow(listOf())
    override val canBeReactedTo: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isReplaced: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val sendError: StateFlow<String?> = MutableStateFlow(null)
    override val isReply: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val canBeEdited: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val canBeRedacted: MutableStateFlow<Boolean> = MutableStateFlow(false)
    @Deprecated("when supported by the homeserver, redactions are applied immediately")
    override val redactionInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val redactionError: MutableStateFlow<String?> = MutableStateFlow(null)
    override val showRedactionWarning: StateFlow<Boolean> = MutableStateFlow(true)
    override val canBeRepliedTo: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val canBeReported: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val reactions: MutableStateFlow<EventReactions> = MutableStateFlow(EventReactions(setOf()))
    override val highlight: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val trustState: MutableStateFlow<TrustState?> = MutableStateFlow(null)

    override fun replace() {}

    override fun endReplace() {}

    override fun redact() {}

    override fun acceptRedactionWarning() {}

    override fun cancelRedactionWarning() {}

    override fun reply() {}

    override fun endReply() {}

    override fun report() {}

    override fun addReaction(reaction: String) {}

    override fun removeReaction(reaction: String) {}

    override fun openTimelineElementMetadata() {}

    override fun openSenderProfile() {}

    override fun jumpTo() {}
}
