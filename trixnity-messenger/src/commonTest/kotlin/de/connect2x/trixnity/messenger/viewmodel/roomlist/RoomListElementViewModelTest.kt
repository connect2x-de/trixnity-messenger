package de.connect2x.trixnity.messenger.viewmodel.roomlist

import de.connect2x.trixnity.client.MatrixClient
import de.connect2x.trixnity.client.media.MediaService
import de.connect2x.trixnity.client.notification.NotificationService
import de.connect2x.trixnity.client.room.RoomService
import de.connect2x.trixnity.client.room.message.MessageBuilder
import de.connect2x.trixnity.client.room.message.text
import de.connect2x.trixnity.client.rtc.RtcService
import de.connect2x.trixnity.client.store.Room
import de.connect2x.trixnity.client.store.RoomOutboxMessage
import de.connect2x.trixnity.client.store.RoomUser
import de.connect2x.trixnity.client.store.RoomUserReceipts
import de.connect2x.trixnity.client.store.TimelineEvent
import de.connect2x.trixnity.client.store.eventId
import de.connect2x.trixnity.client.store.originTimestamp
import de.connect2x.trixnity.client.user.UserService
import de.connect2x.trixnity.clientserverapi.client.MatrixClientServerApiClient
import de.connect2x.trixnity.clientserverapi.client.RoomApiClient
import de.connect2x.trixnity.clientserverapi.client.SyncState
import de.connect2x.trixnity.clientserverapi.client.UserApiClient
import de.connect2x.trixnity.core.ErrorResponse
import de.connect2x.trixnity.core.MSC4143
import de.connect2x.trixnity.core.MatrixServerException
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.Profile
import de.connect2x.trixnity.core.model.ProfileField
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent.MessageEvent
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent.StateEvent
import de.connect2x.trixnity.core.model.events.m.IgnoredUserListEventContent
import de.connect2x.trixnity.core.model.events.m.MarkedUnreadEventContent
import de.connect2x.trixnity.core.model.events.m.ReactionEventContent
import de.connect2x.trixnity.core.model.events.m.ReceiptEventContent
import de.connect2x.trixnity.core.model.events.m.ReceiptType
import de.connect2x.trixnity.core.model.events.m.RelatesTo
import de.connect2x.trixnity.core.model.events.m.room.AvatarEventContent
import de.connect2x.trixnity.core.model.events.m.room.CreateEventContent
import de.connect2x.trixnity.core.model.events.m.room.EncryptedMessageEventContent.MegolmEncryptedMessageEventContent
import de.connect2x.trixnity.core.model.events.m.room.HistoryVisibilityEventContent
import de.connect2x.trixnity.core.model.events.m.room.JoinRulesEventContent
import de.connect2x.trixnity.core.model.events.m.room.MemberEventContent
import de.connect2x.trixnity.core.model.events.m.room.Membership
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import de.connect2x.trixnity.core.model.events.m.rtc.RtcApplicationMember
import de.connect2x.trixnity.core.model.events.m.rtc.RtcMemberEventContent
import de.connect2x.trixnity.core.model.events.m.rtc.RtcMemberId
import de.connect2x.trixnity.core.model.events.m.rtc.RtcSlotId
import de.connect2x.trixnity.core.model.keys.KeyValue
import de.connect2x.trixnity.core.model.keys.MegolmMessageValue
import de.connect2x.trixnity.messenger.abi.TrixnityMessengerCallApi
import de.connect2x.trixnity.messenger.configureTestLogging
import de.connect2x.trixnity.messenger.continually
import de.connect2x.trixnity.messenger.createTestDefaultTrixnityMessengerModules
import de.connect2x.trixnity.messenger.eventually
import de.connect2x.trixnity.messenger.resetMocks
import de.connect2x.trixnity.messenger.testDispatcher
import de.connect2x.trixnity.messenger.testMatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.OutboxElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.util.RoomInviter
import de.connect2x.trixnity.messenger.viewmodel.util.RoomName
import de.connect2x.trixnity.messenger.viewmodel.util.RoomPresence
import de.connect2x.trixnity.messenger.viewmodel.util.UserBlocking
import dev.mokkery.answering.BlockingAnsweringScope
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.*
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import kotlinx.serialization.json.JsonObject
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(MSC4143::class)
class RoomListElementViewModelTest {
    val matrixClientMock = mock<MatrixClient>()

    val roomServiceMock = mock<RoomService>()

    val userServiceMock = mock<UserService>()

    val mediaServiceMock = mock<MediaService>()
    val notificationService = mock<NotificationService>()

    val rtcServiceMock = mock<RtcService>()

    val matrixClientServerApiClientMock = mock<MatrixClientServerApiClient>()

    val roomsApiClientMock = mock<RoomApiClient>()

    val usersApiClientMock = mock<UserApiClient>()

    val roomPresenceMock = mock<RoomPresence>()

    val roomNameMock = mock<RoomName>()

    val userBlockingMock = mock<UserBlocking>()

    val roomInviter = mock<RoomInviter>()

    val clock = mock<Clock>()

    private val onRoomSelectedMock = mock<Function0<Unit>>()

    private val roomId = RoomId("!room")
    private val roomId1 = RoomId("!room1")
    private val roomId2 = RoomId("!room2")
    private val roomId3 = RoomId("!room3")
    private val roomId4 = RoomId("!room4")

    private val me = UserId("test", "server")
    private val user2 = UserId("user2", "server")
    private val user3 = UserId("user3", "server")

    val profile = Profile(ProfileField.DisplayName(""))

    private val user2Flow = MutableStateFlow(RoomUser(roomId, userId = user2, name = "User 2", event = memberEvent()))

    var roomByIdMocker: BlockingAnsweringScope<Flow<Room?>>

    private val isUnreadFlow = MutableSharedFlow<Boolean>(1).also { it.tryEmit(false) }

    private val originalEventId = EventId("\$original")
    private val replyEventId = EventId("\$reply")

    init {
        resetMocks(
            matrixClientMock,
            matrixClientServerApiClientMock,
            roomsApiClientMock,
            usersApiClientMock,
            roomPresenceMock,
            roomNameMock,
            roomInviter,
            userBlockingMock,
            clock,
            onRoomSelectedMock,
            notificationService,
            rtcServiceMock,
        )
        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { notificationService }
                            single { rtcServiceMock }
                        }
                    )
                }
                .koin
        every { matrixClientMock.userId } returns me
        every { matrixClientMock.syncState } returns MutableStateFlow(SyncState.RUNNING)
        every { matrixClientMock.profile } returns MutableStateFlow(profile)
        every { matrixClientMock.api } returns matrixClientServerApiClientMock
        every { matrixClientServerApiClientMock.room } returns roomsApiClientMock
        every { matrixClientServerApiClientMock.user } returns usersApiClientMock
        everySuspend { userBlockingMock.blockUser(any(), any(), any(), any()) } returns Unit

        every { roomServiceMock.getDraftMessage(any()) } returns flowOf(null)
        every { rtcServiceMock.getMembers(any()) } returns flowOf(emptyMap())
        every { roomServiceMock.getState(roomId, CreateEventContent::class, any()) } returns flowOf(null)
        every { roomServiceMock.getState(roomId, MemberEventContent::class, any()) } returns flowOf(null)
        every { roomServiceMock.getTimelineEvent(roomId, any()) } returns MutableStateFlow(null)
        every { roomServiceMock.getState(any(), JoinRulesEventContent::class, any()) } returns
            MutableStateFlow(
                StateEvent(
                    content = JoinRulesEventContent(joinRule = JoinRulesEventContent.JoinRule.Private),
                    EventId("1"),
                    me,
                    roomId,
                    0L,
                    stateKey = "",
                )
            )
        every { roomServiceMock.getState(any(), HistoryVisibilityEventContent::class, any()) } returns
            MutableStateFlow(
                StateEvent(
                    content =
                        HistoryVisibilityEventContent(
                            historyVisibility = HistoryVisibilityEventContent.HistoryVisibility.JOINED
                        ),
                    id = EventId("1"),
                    sender = me,
                    roomId = roomId,
                    originTimestamp = 0L,
                    stateKey = "",
                )
            )
        every { roomServiceMock.getAccountData(any(), MarkedUnreadEventContent::class, any()) } returns flowOf(null)

        every { userServiceMock.getById(roomId1, me) } returns
            MutableStateFlow(RoomUser(roomId1, userId = me, name = "Me", event = memberEvent()))
        every { userServiceMock.getById(roomId2, me) } returns
            MutableStateFlow(RoomUser(roomId2, userId = me, name = "Me", event = memberEvent()))
        every { userServiceMock.getById(any(), user2) } returns
            MutableStateFlow(RoomUser(RoomId(""), UserId(""), "User 2", memberEvent()))
        every { userServiceMock.getById(roomId1, user2) } returns user2Flow
        every { userServiceMock.getById(roomId1, user3) } returns
            MutableStateFlow(RoomUser(roomId1, userId = user3, name = "User 3", event = memberEvent()))

        every { roomServiceMock.getState(any(), AvatarEventContent::class, any()) } returns MutableStateFlow(null)
        everySuspend { roomsApiClientMock.leaveRoom(any(), any()) } returns Result.success(Unit)
        every { roomServiceMock.usersTyping } returns MutableStateFlow(mapOf())

        roomByIdMocker = every { roomServiceMock.getById(roomId) }
        roomByIdMocker returns
            MutableStateFlow(
                Room(roomId, isDirect = false, encrypted = true, membership = Membership.INVITE, membersLoaded = false)
            )

        every { roomPresenceMock.invoke(matrixClientMock, any()) } returns MutableStateFlow(null)

        every { roomNameMock.getRoomName(any<RoomId>(), matrixClientMock, any()) } returns flowOf("RoomName")
        every { clock.now() } returns Instant.parse("2021-11-03T15:00:00Z")
        every { notificationService.getCount(any()) } returns flowOf(0)
        every { notificationService.isUnread(any()) } returns isUnreadFlow
        every { roomServiceMock.getOutbox(any()) } returns flowOf(emptyList())
    }

    @BeforeTest
    fun setup() {
        configureTestLogging()
    }

    @Test
    fun `show time for last messages that were sent today and the date for messages from yesterday onwards`() =
        runTest {
            val room1LastEvent = timelineEvent(EventId("event1"), clock.now().minus(1.seconds))
            every { roomServiceMock.getTimelineEvent(roomId1, room1LastEvent.eventId) } returns flowOf(room1LastEvent)
            val room2LastEvent = timelineEvent(EventId("event2"), clock.now().minus(1.minutes))
            every { roomServiceMock.getTimelineEvent(roomId2, room2LastEvent.eventId) } returns flowOf(room2LastEvent)
            val room3LastEvent = timelineEvent(EventId("event3"), clock.now().minus(1.hours))
            every { roomServiceMock.getTimelineEvent(roomId3, room3LastEvent.eventId) } returns flowOf(room3LastEvent)
            val room4LastEvent = timelineEvent(EventId("event4"), clock.now().minus(1.days))
            every { roomServiceMock.getTimelineEvent(roomId4, room4LastEvent.eventId) } returns flowOf(room4LastEvent)

            val room1 =
                Room(
                    roomId1,
                    lastRelevantEventId = room1LastEvent.eventId,
                    lastRelevantEventTimestamp = Instant.fromEpochMilliseconds(room1LastEvent.originTimestamp),
                )
            val room2 =
                Room(
                    roomId2,
                    lastRelevantEventId = room2LastEvent.eventId,
                    lastRelevantEventTimestamp = Instant.fromEpochMilliseconds(room2LastEvent.originTimestamp),
                )
            val room3 =
                Room(
                    roomId3,
                    lastRelevantEventId = room3LastEvent.eventId,
                    lastRelevantEventTimestamp = Instant.fromEpochMilliseconds(room3LastEvent.originTimestamp),
                )
            val room4 =
                Room(
                    roomId4,
                    lastRelevantEventId = room4LastEvent.eventId,
                    lastRelevantEventTimestamp = Instant.fromEpochMilliseconds(room4LastEvent.originTimestamp),
                )

            every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
            every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
            every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)
            every { roomServiceMock.getById(roomId4) } returns MutableStateFlow(room4)

            roomListElementViewModel(roomId1).time.first { it == "15:59" }
            roomListElementViewModel(roomId2).time.first { it == "15:59" }
            roomListElementViewModel(roomId3).time.first { it == "15:00" }
            roomListElementViewModel(roomId4).time.first { it == "02.11.21" }
        }

    @Test
    fun `display last message for text messages and decrypted text messages`() = runTest {
        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val room2 = Room(roomId2, lastEventId = eventId2, isDirect = true, lastRelevantEventId = eventId2)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(timelineEvent(eventId1, Clock.System.now(), "Hello!"))
        every { roomServiceMock.getTimelineEvent(roomId2, eventId2) } returns
            flowOf(timelineEventEncrypted(eventId2, Clock.System.now().minus(1.days), "What's up?"))

        roomListElementViewModel(roomId1).lastMessage.first { it == "Hello!" }
        roomListElementViewModel(roomId2).lastMessage.first { it == "What's up?" }
    }

    @Test
    fun `display last message as empty when unknown`() = runTest {
        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(null)

        val cut = roomListElementViewModel(roomId1)
        cut.lastMessage.launchIn(backgroundScope)
        cut.lastEventViewModel.launchIn(backgroundScope)
        eventually(500.milliseconds) {
            cut.lastMessage.value shouldBe ""
            cut.lastEventViewModel.value.shouldBeNull()
        }
    }

    @Test
    fun `show 'you' as the author in the last message in a direct room when last message was sent by me`() = runTest {
        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val room2 = Room(roomId2, lastEventId = eventId2, isDirect = true, lastRelevantEventId = eventId2)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(timelineEvent(eventId1, Clock.System.now(), "Hello!", sender = me))
        every { roomServiceMock.getTimelineEvent(roomId2, eventId2) } returns
            flowOf(timelineEventEncrypted(eventId2, Clock.System.now().minus(1.days), "What's up?", sender = me))
        val cut = roomListElementViewModel(roomId1)
        val cut2 = roomListElementViewModel(roomId2)

        cut.lastMessage.launchIn(backgroundScope)
        cut2.lastMessage.launchIn(backgroundScope)

        eventually(500.milliseconds) {
            cut.lastMessage.value shouldBe "you: Hello!"
            cut2.lastMessage.value shouldBe "you: What's up?"
        }
    }

    @Test
    fun `display draft message if there is one`() = runTest {
        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val room2 = Room(roomId2, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(timelineEvent(eventId1, Clock.System.now(), "Hello!"))
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns flowOf()
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()

        val builder: (suspend MessageBuilder.() -> Unit) = { text("hi") }
        val content = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, me).build(builder)
        content.shouldNotBeNull()

        every { roomServiceMock.getDraftMessage(roomId1) } returns
            flowOf(
                RoomOutboxMessage(
                    roomId = roomId,
                    transactionId = "0",
                    content = content,
                    createdAt = Clock.System.now(),
                    sentAt = null,
                    eventId = null,
                    sendError = null,
                    keepMediaInCache = true,
                    isDraft = true,
                )
            )

        val cut = roomListElementViewModel(roomId1)
        cut.lastMessage.launchIn(backgroundScope)
        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) {
            cut.lastMessage.value shouldBe "draft: hi"
            cut.lastEventViewModel.value?.key shouldBe "0"
        }
    }

    @Test
    fun `set sender to null if there is a draft message`() = runTest {
        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = false, lastRelevantEventId = eventId1)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(timelineEvent(eventId1, Clock.System.now(), "Hello!"))

        val builder: (suspend MessageBuilder.() -> Unit) = { text("hi") }
        val content = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, me).build(builder)
        content.shouldNotBeNull()

        every { roomServiceMock.getDraftMessage(roomId1) } returns
            flowOf(
                RoomOutboxMessage(
                    roomId = roomId,
                    transactionId = "0",
                    content = content,
                    createdAt = Clock.System.now(),
                    sentAt = null,
                    eventId = null,
                    sendError = null,
                    keepMediaInCache = true,
                    isDraft = true,
                )
            )

        val cut = roomListElementViewModel(roomId1)
        cut.lastMessage.launchIn(backgroundScope)

        eventually(500.milliseconds) { cut.lastMessage.value shouldBe "draft: hi" }
    }

    @Test
    fun `display draft message if there is one and no message in room`() = runTest {
        val room1 = Room(roomId1, lastEventId = null, isDirect = true, lastRelevantEventId = null)
        val room2 = Room(roomId2, lastEventId = null, isDirect = true, lastRelevantEventId = null)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getTimelineEvent(roomId1, any()) } returns flowOf(null)
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns flowOf()
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()

        val builder: (suspend MessageBuilder.() -> Unit) = { text("should I send this?") }
        val content = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, me).build(builder)
        content.shouldNotBeNull()

        every { roomServiceMock.getDraftMessage(roomId1) } returns
            flowOf(
                RoomOutboxMessage(
                    roomId = roomId,
                    transactionId = "0",
                    content = content,
                    createdAt = Clock.System.now(),
                    sentAt = null,
                    eventId = null,
                    sendError = null,
                    keepMediaInCache = true,
                    isDraft = true,
                )
            )

        val cut = roomListElementViewModel(roomId1)
        cut.lastMessage.launchIn(backgroundScope)
        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) {
            cut.lastMessage.value shouldBe "draft: should I send this?"
            cut.lastEventViewModel.value?.key shouldBe "0"
        }
    }

    @Test
    fun `display a special text for file based messages not encrypted and decrypted`() = runTest {
        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val room2 = Room(roomId2, lastEventId = eventId2, isDirect = true, lastRelevantEventId = eventId2)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(
                TimelineEvent(
                    MessageEvent(
                        RoomMessageEventContent.FileBased.Image(""),
                        eventId1,
                        user2,
                        roomId1,
                        Clock.System.now().toEpochMilliseconds(),
                    ),
                    previousEventId = null,
                    nextEventId = null,
                    gap = null,
                )
            )
        every { roomServiceMock.getTimelineEvent(roomId2, eventId2) } returns
            flowOf(
                TimelineEvent(
                    MessageEvent(
                        MegolmEncryptedMessageEventContent(
                            MegolmMessageValue(""),
                            KeyValue.Curve25519KeyValue(""),
                            deviceId = "",
                            sessionId = "",
                        ),
                        eventId2,
                        user2,
                        roomId2,
                        Clock.System.now().toEpochMilliseconds(),
                    ),
                    Result.success(RoomMessageEventContent.FileBased.Video("")),
                    previousEventId = null,
                    nextEventId = null,
                    gap = null,
                )
            )

        roomListElementViewModel(roomId1).lastMessage.first { it == "Image" }
        roomListElementViewModel(roomId2).lastMessage.first { it == "Video" }
    }

    @Test
    fun `change the RoomElement when the last message in a room changes`() = runTest {
        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val roomFlow = MutableStateFlow(room1)

        every { roomServiceMock.getById(roomId1) } returns roomFlow
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(timelineEvent(eventId1, Clock.System.now(), "Hello!"))
        every { roomServiceMock.getTimelineEvent(roomId1, eventId2) } returns
            flowOf(timelineEvent(eventId2, Clock.System.now(), "A new message."))

        val cut = roomListElementViewModel(roomId1)

        cut.lastMessage.first { it == "Hello!" }
        roomFlow.update { it.copy(lastRelevantEventId = eventId2) }
        cut.lastMessage.first { it == "A new message." }
    }

    @Test
    fun `change the RoomElement when the content of the last message changes`() = runTest {
        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val messageStateFlow = MutableStateFlow(timelineEvent(eventId1, Clock.System.now(), "Hello!"))
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns messageStateFlow

        val cut = roomListElementViewModel(roomId1)

        cut.lastMessage.first { it == "Hello!" }

        messageStateFlow.value = timelineEvent(eventId1, Clock.System.now(), "Hello! I have more.")
        cut.lastMessage.first { it == "Hello! I have more." }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should be null if no relevant timeline event exists`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = null)
        val roomFlow = MutableStateFlow(room1)

        every { roomServiceMock.getById(roomId1) } returns roomFlow

        val cut = roomListElementViewModel(roomId1)

        cut.lastEventViewModel.launchIn(backgroundScope)

        continually(500.milliseconds) { cut.lastEventViewModel.value.shouldBeNull() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `switch the lastEventViewModel once a new relevant event appears`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val roomFlow = MutableStateFlow(room1)

        val timelineEvent = timelineEvent(eventId1, Clock.System.now(), "Hello!")
        val timelineEvent2 = timelineEvent(eventId2, Clock.System.now(), "A new message.")
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns flowOf(flowOf(timelineEvent))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        every { roomServiceMock.getById(roomId1) } returns roomFlow
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId2) } returns flowOf(timelineEvent2)

        val cut = roomListElementViewModel(roomId1)

        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe eventId1.full }

        roomFlow.update { it.copy(lastRelevantEventId = eventId2) }

        eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe eventId2.full }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should show a reply after resubscribing during debounce`() = runTest {
        Dispatchers.setMain(testDispatcher)
        val room = prepareReply()
        val preview = roomListElementViewModel(roomId1).lastEventViewModel
        val subscription = preview.launchIn(backgroundScope)
        runCurrent()
        preview.value?.key shouldBe originalEventId.full

        room.update { it.copy(lastEventId = replyEventId, lastRelevantEventId = replyEventId) }
        runCurrent()
        subscription.cancel()
        runCurrent()

        preview.launchIn(backgroundScope)
        delay(1.seconds)
        preview.value?.key shouldBe replyEventId.full
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should show a reply when the sent outbox entry disappears while loading the sender`() =
        runTest {
            Dispatchers.setMain(testDispatcher)
            val room = prepareReply()
            val sender = MutableSharedFlow<RoomUser>(replay = 1)
            every { userServiceMock.getById(roomId1, me) } returns sender
            val sentReply =
                RoomOutboxMessage(
                    roomId1,
                    "txn",
                    RoomMessageEventContent.TextBased.Text(
                        "Reply",
                        relatesTo = RelatesTo.Reply(RelatesTo.ReplyTo(originalEventId)),
                    ),
                    Instant.fromEpochMilliseconds(1),
                    eventId = replyEventId,
                    sentAt = Instant.fromEpochMilliseconds(2),
                )
            val outbox = MutableStateFlow(listOf(flowOf(sentReply)))
            every { roomServiceMock.getOutbox(roomId1) } returns outbox
            val preview = roomListElementViewModel(roomId1).lastEventViewModel
            preview.launchIn(backgroundScope)
            runCurrent()
            preview.value?.key shouldBe originalEventId.full

            room.update { it.copy(lastEventId = replyEventId, lastRelevantEventId = replyEventId) }
            runCurrent()
            outbox.value = emptyList()
            runCurrent()
            sender.emit(RoomUser(roomId1, userId = me, name = "Me", event = memberEvent()))

            delay(1.seconds)
            preview.value?.key shouldBe replyEventId.full
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `an outbox reaction should not restart the debounce for the same reply`() = runTest {
        Dispatchers.setMain(testDispatcher)
        val room = prepareReply()
        val outbox = MutableStateFlow<List<Flow<RoomOutboxMessage<*>?>>>(emptyList())
        every { roomServiceMock.getOutbox(roomId1) } returns outbox
        val preview = roomListElementViewModel(roomId1).lastEventViewModel
        preview.launchIn(backgroundScope)
        runCurrent()
        preview.value?.key shouldBe originalEventId.full

        room.update { it.copy(lastEventId = replyEventId, lastRelevantEventId = replyEventId) }
        delay(200.milliseconds)
        val reaction =
            RoomOutboxMessage(
                roomId1,
                "reaction",
                ReactionEventContent(RelatesTo.Annotation(replyEventId, "🎉")),
                Instant.fromEpochMilliseconds(3),
            )
        outbox.value = listOf(flowOf(reaction))

        // Only the original 250 ms debounce has elapsed.
        delay(100.milliseconds)
        preview.value?.key shouldBe replyEventId.full
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `preview keeps its text when a draft moves to the outbox with the same transaction id`() = runTest {
        Dispatchers.setMain(testDispatcher)
        prepareReply()
        val message =
            RoomOutboxMessage(
                roomId1,
                "txn",
                RoomMessageEventContent.TextBased.Text("Reply"),
                Instant.fromEpochMilliseconds(2),
            )
        val draft = MutableStateFlow<RoomOutboxMessage<*>?>(message.copy(isDraft = true))
        val outbox = MutableStateFlow<List<Flow<RoomOutboxMessage<*>?>>>(emptyList())
        every { roomServiceMock.getDraftMessage(roomId1) } returns draft
        every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()
        every { roomServiceMock.getOutbox(roomId1) } returns outbox
        val preview = roomListElementViewModel(roomId1).lastEventViewModel
        preview.launchIn(backgroundScope)
        runCurrent()

        fun text() = (preview.value?.element?.value as? RoomMessageTimelineElementViewModel.TextBased<*>)?.body

        text() shouldBe "Reply"
        draft.value = null
        runCurrent()
        text() shouldBe "Reply"
        outbox.value = listOf(flowOf(message))
        runCurrent()
        text() shouldBe "Reply"
        delay(300.milliseconds)
        text() shouldBe "Reply"
        val holder = preview.value as OutboxElementHolderViewModel
        holder.isDraft.first { it != null } shouldBe false
    }

    @Test
    fun `preview keeps its text when a reply moves from the outbox to the timeline within the debounce window`() =
        runTest {
            checkOutboxToTimelinePreview(100.milliseconds)
        }

    @Test
    fun `preview keeps its text when a reply moves from the outbox to the timeline after the debounce window`() =
        runTest {
            checkOutboxToTimelinePreview(1.seconds)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun TestScope.checkOutboxToTimelinePreview(syncDelay: Duration) {
        Dispatchers.setMain(testDispatcher)
        val room = prepareReply()
        val message =
            MutableStateFlow(
                RoomOutboxMessage(
                    roomId1,
                    "txn",
                    RoomMessageEventContent.TextBased.Text(
                        "Reply",
                        relatesTo = RelatesTo.Reply(RelatesTo.ReplyTo(originalEventId)),
                    ),
                    Instant.fromEpochMilliseconds(1),
                )
            )
        val outbox = MutableStateFlow(listOf(message))
        every { roomServiceMock.getOutbox(roomId1) } returns outbox
        every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()
        val preview = roomListElementViewModel(roomId1).lastEventViewModel
        val visibleTexts = mutableListOf<String?>()
        backgroundScope.launch {
            preview
                .flatMapLatest { it?.element ?: flowOf(null) }
                .collect { element ->
                    visibleTexts += (element as? RoomMessageTimelineElementViewModel.TextBased<*>)?.body
                }
        }
        runCurrent()
        preview.value?.key shouldBe "txn"
        visibleTexts.last() shouldBe "Reply"
        visibleTexts.clear()

        message.update { it.copy(sentAt = Instant.fromEpochMilliseconds(2), eventId = replyEventId) }
        delay(syncDelay)

        room.update { it.copy(lastEventId = replyEventId, lastRelevantEventId = replyEventId) }
        runCurrent()
        // The sent entry can remain in the outbox long after the timeline has caught up.
        delay(300.milliseconds)
        preview.value?.key shouldBe replyEventId.full
        outbox.value = emptyList()
        delay(300.milliseconds)
        preview.value?.key shouldBe replyEventId.full
        visibleTexts.distinct() shouldBe listOf("Reply")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a newer timeline event supersedes a sent outbox preview even if sync skips the sent event`() = runTest {
        Dispatchers.setMain(testDispatcher)
        val room = prepareReply()
        val message =
            MutableStateFlow(
                RoomOutboxMessage(
                    roomId1,
                    "txn",
                    RoomMessageEventContent.TextBased.Text("Outgoing"),
                    Instant.fromEpochMilliseconds(1),
                )
            )
        every { roomServiceMock.getOutbox(roomId1) } returns flowOf(listOf(message))
        every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()
        val preview = roomListElementViewModel(roomId1).lastEventViewModel
        preview.launchIn(backgroundScope)
        runCurrent()
        preview.value?.key shouldBe "txn"

        message.update { it.copy(sentAt = Instant.fromEpochMilliseconds(2), eventId = EventId("\$outgoing")) }
        delay(300.milliseconds)
        preview.value?.key shouldBe "txn"
        room.update { it.copy(lastEventId = replyEventId, lastRelevantEventId = replyEventId) }
        delay(300.milliseconds)
        preview.value?.key shouldBe replyEventId.full

        // Reverting the relevant event must not bring back the old outbox preview.
        room.update { it.copy(lastRelevantEventId = originalEventId) }
        delay(300.milliseconds)
        preview.value?.key shouldBe originalEventId.full
    }

    private fun prepareReply(): MutableStateFlow<Room> {
        val room = MutableStateFlow(Room(roomId1, lastEventId = originalEventId, lastRelevantEventId = originalEventId))
        val original = timelineEvent(originalEventId, Instant.fromEpochMilliseconds(0), "Hello!")
        val reply =
            timelineEvent(
                replyEventId,
                Instant.fromEpochMilliseconds(2),
                "Reply",
                sender = me,
                replyTo = originalEventId,
            )
        every { roomServiceMock.getById(roomId1) } returns room
        every { roomServiceMock.getTimelineEvent(roomId1, originalEventId) } returns flowOf(original)
        every { roomServiceMock.getTimelineEvent(roomId1, replyEventId) } returns flowOf(reply)
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns flowOf(flowOf(original))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        return room
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should take the last outbox event when it was created more recently than the newest timeline event`() =
        runTest {
            Dispatchers.setMain(testDispatcher)

            val eventId1 = EventId("\$event1")
            val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
            val roomFlow = MutableStateFlow(room1)

            val timelineEvent = timelineEvent(eventId1, Instant.fromEpochMilliseconds(0), "Hello!")
            val outboxMessage =
                RoomOutboxMessage(
                    roomId1,
                    "0",
                    RoomMessageEventContent.TextBased.Text("I'm in the outbox"),
                    Instant.fromEpochMilliseconds(1),
                )

            every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns
                flowOf(flowOf(timelineEvent))
            every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
            every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
            every { roomServiceMock.getById(roomId1) } returns roomFlow
            every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
            every { roomServiceMock.getOutbox(any()) } returns flowOf(listOf(flowOf(outboxMessage)))
            every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()

            val cut = roomListElementViewModel(roomId1)

            cut.lastEventViewModel.launchIn(backgroundScope)

            eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe "0" }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should take the last timeline event when an outbox event exists but is already part of the timeline`() =
        runTest {
            Dispatchers.setMain(testDispatcher)

            val eventId1 = EventId("\$event1")
            val outboxEventEventId = EventId("\$outbox1")
            val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
            val roomFlow = MutableStateFlow(room1)

            val timelineEvent = timelineEvent(eventId1, Instant.fromEpochMilliseconds(1), "Hello!")
            val outboxMessage =
                RoomOutboxMessage(
                    roomId1,
                    "0",
                    RoomMessageEventContent.TextBased.Text("I'm in the outbox"),
                    Instant.fromEpochMilliseconds(0),
                    eventId = outboxEventEventId,
                    sentAt = Instant.fromEpochMilliseconds(0),
                )
            val outboxTimelineEvent =
                timelineEvent(outboxEventEventId, Instant.fromEpochMilliseconds(0), "I'm in the outbox")
            every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns
                flowOf(flowOf(outboxTimelineEvent), flowOf(timelineEvent))
            every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
            every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
            every { roomServiceMock.getById(roomId1) } returns roomFlow
            every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
            every { roomServiceMock.getTimelineEvent(roomId1, outboxEventEventId) } returns flowOf(outboxTimelineEvent)
            every { roomServiceMock.getOutbox(any()) } returns flowOf(listOf(flowOf(outboxMessage)))
            every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()

            val cut = roomListElementViewModel(roomId1)

            cut.lastEventViewModel.launchIn(backgroundScope)

            eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe eventId1.full }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should take the last outbox event when there are multiple`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val roomFlow = MutableStateFlow(room1)

        val timelineEvent = timelineEvent(eventId1, Instant.fromEpochMilliseconds(0), "Hello!")
        val outboxMessage =
            RoomOutboxMessage(
                roomId1,
                "0",
                RoomMessageEventContent.TextBased.Text("I'm in the outbox"),
                Instant.fromEpochMilliseconds(1),
            )
        val outboxMessage2 =
            RoomOutboxMessage(
                roomId1,
                "1",
                RoomMessageEventContent.TextBased.Text("I'm also in the outbox"),
                Instant.fromEpochMilliseconds(2),
            )
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns flowOf(flowOf(timelineEvent))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        every { roomServiceMock.getById(roomId1) } returns roomFlow
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
        every { roomServiceMock.getOutbox(any()) } returns flowOf(listOf(flowOf(outboxMessage), flowOf(outboxMessage2)))
        every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()

        val cut = roomListElementViewModel(roomId1)

        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe "1" }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should ignore non relevant outbox events like reactions`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val roomFlow = MutableStateFlow(room1)

        val timelineEvent = timelineEvent(eventId1, Clock.System.now(), "Hello!")
        val outboxReaction =
            RoomOutboxMessage(
                eventId = eventId2,
                roomId = roomId1,
                transactionId = "1",
                createdAt = Clock.System.now(),
                content = ReactionEventContent(RelatesTo.Annotation(eventId1, "🎉")),
            )

        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns
            flowOf(flowOf(timelineEvent), flowOf(timelineEvent))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        every { roomServiceMock.getById(roomId1) } returns roomFlow
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
        every { roomServiceMock.getOutbox(any()) } returns flowOf(listOf(flowOf(outboxReaction)))

        val cut = roomListElementViewModel(roomId1)

        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe eventId1.full }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should ignore outbox events that are already in the timeline and not the last relevant event`() =
        runTest {
            Dispatchers.setMain(testDispatcher)

            val eventId1 = EventId("\$event1")
            val eventId2 = EventId("\$event2")
            val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
            val roomFlow = MutableStateFlow(room1)

            val timelineEvent = timelineEvent(eventId1, Clock.System.now(), "Hello!")
            val timelineEventFromOutbox =
                timelineEvent(eventId2, sentAt = Clock.System.now(), roomId = roomId1, body = "I'm in the outbox")
            val outboxReaction =
                RoomOutboxMessage(
                    eventId = eventId2,
                    roomId = roomId1,
                    transactionId = "1",
                    createdAt = Clock.System.now(),
                    sentAt = Clock.System.now(),
                    content = RoomMessageEventContent.TextBased.Text("I'm in the outbox"),
                )

            every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns
                flowOf(flowOf(timelineEventFromOutbox), flowOf(timelineEvent))
            every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
            every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
            every { roomServiceMock.getById(roomId1) } returns roomFlow
            every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
            every { roomServiceMock.getTimelineEvent(roomId1, eventId2) } returns flowOf(timelineEventFromOutbox)
            every { roomServiceMock.getOutbox(any()) } returns flowOf(listOf(flowOf(outboxReaction)))

            val cut = roomListElementViewModel(roomId1)

            cut.lastEventViewModel.launchIn(backgroundScope)

            eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe eventId1.full }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should ignore replace events for older events in the outbox`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val roomFlow = MutableStateFlow(room1)

        val timelineEvent = timelineEvent(eventId1, Clock.System.now(), "Hello!")
        val timelineEvent2 = timelineEvent(eventId2, Clock.System.now(), "A new message.")
        val outboxReplacement =
            RoomOutboxMessage(
                roomId1,
                "0",
                RoomMessageEventContent.TextBased.Text(
                    "* I'm in the outbox",
                    relatesTo =
                        RelatesTo.Replace(eventId2, RoomMessageEventContent.TextBased.Text("* I'm in the outbox")),
                ),
                Clock.System.now(),
            )
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns
            flowOf(flowOf(timelineEvent2), flowOf(timelineEvent))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        every { roomServiceMock.getById(roomId1) } returns roomFlow
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId2) } returns flowOf(timelineEvent2)
        every { roomServiceMock.getOutbox(any()) } returns flowOf(listOf(flowOf(outboxReplacement)))

        val cut = roomListElementViewModel(roomId1)

        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe eventId1.full }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `lastEventViewModel should keep replace events for the current relevant event in the outbox`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val eventId2 = EventId("\$event2")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        val roomFlow = MutableStateFlow(room1)

        val timelineEvent = timelineEvent(eventId1, Clock.System.now(), "Hello!")
        val timelineEvent2 = timelineEvent(eventId2, Clock.System.now(), "A new message.")
        val outboxReplacement =
            RoomOutboxMessage(
                roomId1,
                "0",
                RoomMessageEventContent.TextBased.Text(
                    "* I'm in the outbox",
                    relatesTo =
                        RelatesTo.Replace(eventId1, RoomMessageEventContent.TextBased.Text("* I'm in the outbox")),
                ),
                Clock.System.now(),
            )
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns
            flowOf(flowOf(timelineEvent2), flowOf(timelineEvent))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)
        every { roomServiceMock.getById(roomId1) } returns roomFlow
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId2) } returns flowOf(timelineEvent2)
        every { roomServiceMock.getOutbox(any()) } returns flowOf(listOf(flowOf(outboxReplacement)))
        every { roomServiceMock.getLastTimelineEvents(any(), any()) } returns flowOf()

        val cut = roomListElementViewModel(roomId1)

        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) { cut.lastEventViewModel.value?.key shouldBe "0" }
    }

    @Test
    fun `show the author of a message in a room with multiple users`() = runTest {
        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = false, lastRelevantEventId = eventId1)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(timelineEvent(eventId1, Clock.System.now(), "Hello!"))

        val cut = roomListElementViewModel(roomId1)
        cut.lastMessage.launchIn(backgroundScope)

        eventually(500.milliseconds) { cut.lastMessage.value shouldBe "User 2: Hello!" }
    }

    @Test
    fun `show the author of a message in a room with multiple users if the message was by me`() = runTest {
        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = false, lastRelevantEventId = eventId1)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns
            flowOf(timelineEvent(eventId1, Clock.System.now(), "Hello!", sender = me))

        val cut = roomListElementViewModel(roomId1)
        cut.lastMessage.launchIn(backgroundScope)
        eventually(500.milliseconds) { cut.lastMessage.value shouldBe "you: Hello!" }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `not show the author of a message in a direct room even it was not by me`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = true, lastRelevantEventId = eventId1)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        val timelineEvent = timelineEvent(eventId1, Clock.System.now(), "Hello!")
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns flowOf(flowOf(timelineEvent))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)

        val cut = roomListElementViewModel(roomId1)
        cut.lastMessage.launchIn(backgroundScope)
        cut.lastEventViewModel.launchIn(backgroundScope)

        eventually(500.milliseconds) {
            cut.lastMessage.value shouldBe "Hello!"
            cut.lastEventViewModel.value?.key shouldBe eventId1.full
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `change the username in the last message in case the username changes`() = runTest {
        Dispatchers.setMain(testDispatcher)

        val eventId1 = EventId("\$event1")
        val room1 = Room(roomId1, lastEventId = eventId1, isDirect = false, lastRelevantEventId = eventId1)
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        val timelineEvent = timelineEvent(eventId1, Clock.System.now(), "Hello!")
        every { roomServiceMock.getTimelineEvent(roomId1, eventId1) } returns flowOf(timelineEvent)
        every { roomServiceMock.getTimelineEvents(any(), any(), any(), any()) } returns flowOf(flowOf(timelineEvent))
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(emptyMap())
        every { userServiceMock.canSendEvent(any(), eventClass = any()) } returns flowOf(true)

        val cut = roomListElementViewModel(roomId1)

        cut.lastMessage.launchIn(backgroundScope)
        cut.lastEventViewModel.launchIn(backgroundScope)
        eventually(500.milliseconds) {
            cut.lastMessage.value shouldBe "User 2: Hello!"
            cut.lastEventViewModel.value?.key shouldBe eventId1.full
        }
        user2Flow.value = RoomUser(roomId1, user2, "User 2 new", memberEvent())
        eventually(500.milliseconds) {
            cut.lastMessage.value shouldBe "User 2 new: Hello!"
            cut.lastEventViewModel.value?.key shouldBe eventId1.full
        }
    }

    @Test
    fun `reject invitation to room and block user when requested`() = runTest {
        val eventId1 = EventId("\$event1")
        val room = Room(roomId, lastEventId = eventId1, isDirect = false)
        val baseIgnored = mapOf(UserId("do_not_want", "localhost") to JsonObject(emptyMap()))
        val user2Ignored = mapOf(user2 to JsonObject(emptyMap()))
        val newIgnored = baseIgnored + user2Ignored

        every { roomServiceMock.getById(roomId) } returns MutableStateFlow(room)
        every { roomServiceMock.getTimelineEvent(roomId, eventId1) } returns
            flowOf(
                TimelineEvent(
                    event = inviteEvent(),
                    content = Result.success(inviteEvent().content),
                    previousEventId = null,
                    nextEventId = null,
                    gap = null,
                )
            )

        every { userServiceMock.getAccountData(IgnoredUserListEventContent::class) } returns
            MutableStateFlow(IgnoredUserListEventContent(baseIgnored))

        everySuspend { usersApiClientMock.setAccountData(content = any(), userId = any(), key = any()) } returns
            Result.success(Unit)

        everySuspend { roomInviter.getInviter(any(), any()) } returns user2

        val cut = roomListElementViewModel(roomId)
        cut.rejectInvitationAndBlockInviter()
        yield()

        verifySuspend {
            userServiceMock.getAccountData(IgnoredUserListEventContent::class)
            usersApiClientMock.setAccountData(IgnoredUserListEventContent(newIgnored), me, any())
        }
    }

    @Test
    fun `update rejectInvitationInProgress when rejecting invitation and blocking user succeeds`() = runTest {
        val eventId1 = EventId("\$event1")
        val room = Room(roomId, lastEventId = eventId1, isDirect = false)

        every { roomServiceMock.getById(roomId) } returns MutableStateFlow(room)
        every { roomServiceMock.getTimelineEvent(roomId, eventId1) } returns
            flowOf(
                TimelineEvent(
                    event = inviteEvent(),
                    content = Result.success(inviteEvent().content),
                    previousEventId = null,
                    nextEventId = null,
                    gap = null,
                )
            )

        every { userServiceMock.getAccountData(IgnoredUserListEventContent::class) } returns
            MutableStateFlow(
                IgnoredUserListEventContent(mapOf(UserId("do_not_want", "localhost") to JsonObject(emptyMap())))
            )

        everySuspend { usersApiClientMock.setAccountData(content = any(), userId = any(), key = any()) } returns
            Result.success(Unit)

        everySuspend { roomInviter.getInviter(any(), any()) } returns user2

        val cut = roomListElementViewModel(roomId)

        cut.rejectInvitationAndBlockInviter()
        yield()
        cut.rejectInvitationInProgress.value shouldBe true

        delay(10.seconds)
        cut.rejectInvitationInProgress.value shouldBe false
    }

    @Test
    fun `update rejectInvitationInProgress when rejecting invitation and blocking user fails`() = runTest {
        val eventId1 = EventId("\$event1")
        val room = Room(roomId, lastEventId = eventId1, isDirect = false)

        every { roomServiceMock.getById(roomId) } returns MutableStateFlow(room)
        every { roomServiceMock.getTimelineEvent(roomId, eventId1) } returns
            flowOf(
                TimelineEvent(
                    event = inviteEvent(),
                    content = Result.success(inviteEvent().content),
                    previousEventId = null,
                    nextEventId = null,
                    gap = null,
                )
            )

        every { userServiceMock.getAccountData(IgnoredUserListEventContent::class) } returns
            MutableStateFlow(
                IgnoredUserListEventContent(mapOf(UserId("do_not_want", "localhost") to JsonObject(emptyMap())))
            )

        everySuspend { usersApiClientMock.setAccountData(content = any(), userId = any(), key = any()) } returns
            Result.success(Unit)

        everySuspend { roomInviter.getInviter(any(), any()) } returns user2
        everySuspend { roomsApiClientMock.leaveRoom(any(), any()) } returns Result.failure(Throwable())

        val cut = roomListElementViewModel(roomId)

        cut.rejectInvitationAndBlockInviter()
        yield()
        cut.rejectInvitationInProgress.value shouldBe true

        delay(10.seconds)
        cut.rejectInvitationInProgress.value shouldBe false
    }

    @Test
    fun `reject invitation should show error and not forget server locally`() = runTest {
        everySuspend { roomsApiClientMock.leaveRoom(any(), any()) } returns
            Result.failure(IllegalArgumentException("error"))
        everySuspend { roomsApiClientMock.forgetRoom(any()) } returns Result.success(Unit)

        val cut = roomListElementViewModel(roomId)

        cut.rejectInvitation()
        yield()

        cut.rejectInvitationInProgress.value shouldBe false
        cut.error.value.shouldNotBeNull()

        delay(11.seconds)

        verifySuspend(VerifyMode.not) { roomsApiClientMock.forgetRoom(roomId) }
        verifySuspend(VerifyMode.not) { roomServiceMock.forgetRoom(roomId, true) }
    }

    @Test
    fun `reject invitation should show error and not forget server notice room locally if it is CannotLeaveServerNoticeRoom`() =
        runTest {
            everySuspend { roomsApiClientMock.leaveRoom(any(), any()) } returns
                Result.failure(
                    MatrixServerException(
                        statusCode = HttpStatusCode.Forbidden,
                        errorResponse = ErrorResponse.CannotLeaveServerNoticeRoom("error"),
                    )
                )
            everySuspend { roomsApiClientMock.forgetRoom(any()) } returns Result.success(Unit)

            val cut = roomListElementViewModel(roomId)

            cut.rejectInvitation()
            yield()

            cut.rejectInvitationInProgress.value shouldBe false
            cut.error.value.shouldNotBeNull()

            delay(11.seconds)

            verifySuspend(VerifyMode.not) { roomsApiClientMock.forgetRoom(roomId) }
            verifySuspend(VerifyMode.not) { roomServiceMock.forgetRoom(roomId, true) }
        }

    @Test
    fun `knocking - should unknock successfully`() = runTest {
        var left = false
        everySuspend { roomsApiClientMock.leaveRoom(any(), any()) } calls
            {
                left = true
                Result.success(Unit)
            }

        val cut = roomListElementViewModel(roomId)
        delay(500.milliseconds)

        cut.unknock()
        delay(500.milliseconds)

        left shouldBe true
    }

    @Test
    fun `knocking - should handle unknock failure`() = runTest {
        everySuspend { roomsApiClientMock.leaveRoom(any(), any()) } returns Result.failure(Throwable())

        val cut = roomListElementViewModel(roomId)
        delay(500.milliseconds)

        cut.unknock()
        delay(500.milliseconds)
        cut.error.value.shouldNotBeNull()
    }

    @Test
    fun `encryption being turned on should lead to encryption being turned on`() = runTest {
        every { roomServiceMock.getById(roomId) } returns
            MutableStateFlow(
                Room(roomId, isDirect = false, encrypted = true, membership = Membership.INVITE, membersLoaded = false)
            )

        val cut = roomListElementViewModel(roomId)

        delay(10.milliseconds)

        cut.isEncrypted.value shouldBe true
    }

    @OptIn(TrixnityMessengerCallApi::class)
    @Test
    fun `running call should follow joined rtc members`() = runTest {
        val slotId = RtcSlotId("slot")
        val memberId = RtcMemberId("member")
        val members =
            MutableStateFlow<Map<RtcSlotId, Map<Pair<UserId, RtcMemberId>, MessageEvent<RtcMemberEventContent>>>>(
                emptyMap()
            )
        every { rtcServiceMock.getMembers(roomId) } returns members

        val cut = roomListElementViewModel(roomId)

        cut.hasRunningCall.first { hasRunningCall -> hasRunningCall.not() }

        val member = RtcMemberEventContent.Member(memberId)
        val joinEvent: MessageEvent<RtcMemberEventContent> =
            MessageEvent(
                content =
                    RtcMemberEventContent.Join(
                        slotId = slotId,
                        member = member,
                        application = RtcApplicationMember.Unknown("call", JsonObject(emptyMap())),
                        stickyKey = "sticky",
                    ),
                id = EventId("\$join"),
                sender = user2,
                roomId = roomId,
                originTimestamp = 0L,
            )
        members.value = mapOf(slotId to mapOf((user2 to memberId) to joinEvent))

        cut.hasRunningCall.first { hasRunningCall -> hasRunningCall } shouldBe true

        val leaveEvent: MessageEvent<RtcMemberEventContent> =
            MessageEvent(
                content = RtcMemberEventContent.Leave(slotId = slotId, member = member, stickyKey = "sticky"),
                id = EventId("\$leave"),
                sender = user2,
                roomId = roomId,
                originTimestamp = 1L,
            )
        members.value = mapOf(slotId to mapOf((user2 to memberId) to leaveEvent))

        cut.hasRunningCall.first { hasRunningCall -> hasRunningCall.not() } shouldBe false
    }

    @Test
    fun `JoinRule Public should lead to isPublic being true`() = runTest {
        every { roomServiceMock.getState(any(), JoinRulesEventContent::class, any()) } returns
            MutableStateFlow(
                StateEvent(
                    content = JoinRulesEventContent(joinRule = JoinRulesEventContent.JoinRule.Public),
                    id = EventId("1"),
                    sender = me,
                    roomId = roomId,
                    originTimestamp = 0L,
                    stateKey = "",
                )
            )

        val cut = roomListElementViewModel(roomId)

        delay(10.milliseconds)

        cut.isPublic.value shouldBe true
    }

    @Test
    fun `HistoryVisibility World_Readable should lead to isPublic being true`() = runTest {
        every { roomServiceMock.getState(any(), HistoryVisibilityEventContent::class, any()) } returns
            MutableStateFlow(
                StateEvent(
                    content =
                        HistoryVisibilityEventContent(
                            historyVisibility = HistoryVisibilityEventContent.HistoryVisibility.WORLD_READABLE
                        ),
                    id = EventId("1"),
                    sender = me,
                    roomId = roomId,
                    originTimestamp = 0L,
                    stateKey = "",
                )
            )

        val cut = roomListElementViewModel(roomId)

        delay(10.milliseconds)

        cut.isPublic.value shouldBe true
    }

    @Test
    fun `MarkUnread should correctly update the read data of the room`() = runTest {
        val cut = roomListElementViewModel(roomId)
        val job = cut.isUnread.launchIn(this)

        eventually(2.seconds) { cut.isUnread.value shouldBe false }
        every { roomServiceMock.getAccountData(roomId, MarkedUnreadEventContent::class, any()) } returns
            flowOf(MarkedUnreadEventContent(false))
        everySuspend { roomsApiClientMock.setAccountData(MarkedUnreadEventContent(true), any(), any(), any()) } calls
            {
                isUnreadFlow.emit(true)
                Result.success(Unit)
            }
        cut.markUnread()
        eventually(2.seconds) { cut.isUnread.value shouldBe true }
        job.cancel()
    }

    @Test
    fun `MarkUnread should correctly update the read data of the room when null`() = runTest {
        val cut = roomListElementViewModel(roomId)
        val job = cut.isUnread.launchIn(this)

        eventually(2.seconds) { cut.isUnread.value shouldBe false }
        every { roomServiceMock.getAccountData(roomId, MarkedUnreadEventContent::class, any()) } returns flowOf(null)
        everySuspend { roomsApiClientMock.setAccountData(MarkedUnreadEventContent(true), any(), any(), any()) } calls
            {
                isUnreadFlow.emit(true)
                Result.success(Unit)
            }
        cut.markUnread()
        eventually(2.seconds) { cut.isUnread.value shouldBe true }
        job.cancel()
    }

    @Test
    fun `MarkRead should correctly update the read data of the room when room is unread and last event is not read`() =
        runTest {
            var markedLastEventAsRead = false
            var markedRoomUnread = false

            val cut = roomListElementViewModel(roomId)
            val lastTimelineEventId = EventId("Event")
            val lastReadEventId = EventId("ReadEvent")
            mockReadState(
                true,
                lastReadEventId,
                lastTimelineEventId,
                { markedLastEventAsRead = true },
                { markedRoomUnread = true },
            )

            cut.markRead()
            eventually(2.seconds) {
                markedRoomUnread shouldBe true
                markedLastEventAsRead shouldBe true
            }
        }

    @Test
    fun `MarkRead should correctly update the read data of the room when room is not unread and last event is not read`() =
        runTest {
            var markedLastEventAsRead = false
            var markedRoomUnread = false

            val cut = roomListElementViewModel(roomId)
            val lastTimelineEventId = EventId("Event")
            val lastReadEventId = EventId("ReadEvent")
            mockReadState(
                false,
                lastReadEventId,
                lastTimelineEventId,
                { markedLastEventAsRead = true },
                { markedRoomUnread = true },
            )

            cut.markRead()
            eventually(2.seconds) {
                markedRoomUnread shouldBe false
                markedLastEventAsRead shouldBe true
            }
        }

    @Test
    fun `MarkRead should correctly update the read data of the room when room is unread and last event is read`() =
        runTest {
            var markedLastEventAsRead = false
            var markedRoomUnread = false

            val cut = roomListElementViewModel(roomId)
            val lastTimelineEventId = EventId("Event")
            mockReadState(
                true,
                lastTimelineEventId,
                lastTimelineEventId,
                { markedLastEventAsRead = true },
                { markedRoomUnread = true },
            )

            cut.markRead()
            eventually(2.seconds) {
                markedRoomUnread shouldBe true
                markedLastEventAsRead shouldBe false
            }
        }

    @Test
    fun `MarkRead should not update the read data of the room when room is not unread and the last event is read`() =
        runTest {
            var markedLastEventAsRead = false
            var markedRoomUnread = false

            val cut = roomListElementViewModel(roomId)
            val lastTimelineEventId = EventId("Event")
            mockReadState(
                false,
                lastTimelineEventId,
                lastTimelineEventId,
                { markedLastEventAsRead = true },
                { markedRoomUnread = true },
            )

            cut.markRead()
            eventually(2.seconds) {
                markedRoomUnread shouldBe false
                markedLastEventAsRead shouldBe false
            }
        }

    private fun mockReadState(
        isMarkedUnread: Boolean?,
        lastReadEventId: EventId,
        lastEventId: EventId,
        onSetReadMarkersCalled: () -> Unit,
        onSetUnreadStateToFalse: () -> Unit,
    ) {
        every { roomServiceMock.getAccountData(any(), MarkedUnreadEventContent::class, any()) } returns
            flowOf(if (isMarkedUnread != null) MarkedUnreadEventContent(isMarkedUnread) else null)
        everySuspend { roomsApiClientMock.setAccountData(MarkedUnreadEventContent(false), roomId, any(), any()) } calls
            {
                onSetUnreadStateToFalse()
                Result.success(Unit)
            }
        every { userServiceMock.getReceiptsById(roomId, any()) } returns
            flowOf(
                RoomUserReceipts(
                    roomId,
                    user2,
                    mapOf(
                        ReceiptType.PrivateRead to
                            RoomUserReceipts.Receipt(lastReadEventId, ReceiptEventContent.Receipt(1234))
                    ),
                )
            )
        roomByIdMocker returns
            MutableStateFlow(
                Room(
                    roomId,
                    isDirect = false,
                    encrypted = true,
                    membership = Membership.INVITE,
                    membersLoaded = false,
                    lastEventId = lastEventId,
                )
            )
        everySuspend {
            roomsApiClientMock.setReadMarkers(roomId, read = any(), fullyRead = any(), privateRead = any())
        } calls
            {
                onSetReadMarkersCalled()
                Result.success(Unit)
            }
    }

    private fun TestScope.roomListElementViewModel(roomId: RoomId): RoomListElementViewModelImpl {
        val di =
            koinApplication {
                    modules(
                        createTestDefaultTrixnityMessengerModules(mapOf(UserId("test", "server") to matrixClientMock)) +
                            module {
                                single { roomPresenceMock }
                                single { roomNameMock }
                                single { roomInviter }
                                single { clock }
                            }
                    )
                }
                .koin
        val cut =
            RoomListElementViewModelImpl(
                viewModelContext = testMatrixClientViewModelContext(di = di, userId = UserId("test", "server")),
                roomId,
                onRoomSelected = onRoomSelectedMock,
                onRoomClose = {},
            )
        backgroundScope.launch { cut.isPublic.collect() }
        backgroundScope.launch { cut.isEncrypted.collect() }
        return cut
    }

    private fun timelineEvent(
        eventId: EventId,
        sentAt: Instant,
        body: String = "",
        formattedBody: String? = null,
        sender: UserId = user2,
        roomId: RoomId = roomId1,
        replyTo: EventId? = null,
    ) =
        TimelineEvent(
            event =
                MessageEvent(
                    content =
                        RoomMessageEventContent.TextBased.Text(
                            body,
                            formattedBody = formattedBody,
                            relatesTo = replyTo?.let { RelatesTo.Reply(RelatesTo.ReplyTo(it)) },
                        ),
                    id = eventId,
                    sender = sender,
                    roomId = roomId,
                    originTimestamp = sentAt.toEpochMilliseconds(),
                    unsigned = null,
                ),
            previousEventId = null,
            nextEventId = null,
            gap = null,
        )

    private fun timelineEventEncrypted(
        eventId: EventId,
        sentAt: Instant,
        body: String = "",
        formattedBody: String? = null,
        sender: UserId = user2,
    ) =
        TimelineEvent(
            event =
                MessageEvent(
                    content =
                        MegolmEncryptedMessageEventContent(
                            ciphertext = MegolmMessageValue(""),
                            senderKey = KeyValue.Curve25519KeyValue(""),
                            deviceId = "",
                            sessionId = "",
                        ),
                    id = eventId,
                    sender = sender,
                    roomId = roomId1,
                    originTimestamp = sentAt.toEpochMilliseconds(),
                    unsigned = null,
                ),
            content = Result.success(RoomMessageEventContent.TextBased.Text(body, formattedBody = formattedBody)),
            previousEventId = null,
            nextEventId = null,
            gap = null,
        )

    private fun memberEvent() =
        StateEvent(
            content = MemberEventContent(membership = Membership.JOIN),
            id = EventId(""),
            sender = me,
            roomId = roomId,
            originTimestamp = 0L,
            stateKey = "",
        )

    private fun inviteEvent() =
        StateEvent(
            content = MemberEventContent(membership = Membership.INVITE),
            id = EventId("\$event1"),
            sender = user2,
            roomId = roomId,
            originTimestamp = 0L,
            stateKey = me.full,
        )
}
