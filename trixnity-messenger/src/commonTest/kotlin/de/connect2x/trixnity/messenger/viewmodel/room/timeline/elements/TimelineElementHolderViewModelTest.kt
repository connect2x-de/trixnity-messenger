package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements

import de.connect2x.trixnity.client.MatrixClient
import de.connect2x.trixnity.client.key.KeyService
import de.connect2x.trixnity.client.media.MediaService
import de.connect2x.trixnity.client.room.RoomService
import de.connect2x.trixnity.client.room.message.MessageBuilder
import de.connect2x.trixnity.client.store.Room
import de.connect2x.trixnity.client.store.RoomOutboxMessage
import de.connect2x.trixnity.client.store.RoomUser
import de.connect2x.trixnity.client.store.ServerData
import de.connect2x.trixnity.client.store.TimelineEvent
import de.connect2x.trixnity.client.store.TimelineEventRelation
import de.connect2x.trixnity.client.store.eventId
import de.connect2x.trixnity.client.store.originTimestamp
import de.connect2x.trixnity.client.store.sender
import de.connect2x.trixnity.client.user.UserService
import de.connect2x.trixnity.clientserverapi.client.MatrixClientServerApiClient
import de.connect2x.trixnity.clientserverapi.client.RoomApiClient
import de.connect2x.trixnity.clientserverapi.model.media.GetMediaConfig
import de.connect2x.trixnity.clientserverapi.model.server.GetVersions
import de.connect2x.trixnity.core.ErrorResponse
import de.connect2x.trixnity.core.MSC4143
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.ClientEvent
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent.MessageEvent
import de.connect2x.trixnity.core.model.events.MessageEventContent
import de.connect2x.trixnity.core.model.events.RedactedMessageEventContentImpl
import de.connect2x.trixnity.core.model.events.RoomEventContent
import de.connect2x.trixnity.core.model.events.UnknownEventContent
import de.connect2x.trixnity.core.model.events.block.EventContentBlocks
import de.connect2x.trixnity.core.model.events.m.DirectEventContent
import de.connect2x.trixnity.core.model.events.m.FullyReadEventContent
import de.connect2x.trixnity.core.model.events.m.Mentions
import de.connect2x.trixnity.core.model.events.m.RelatesTo
import de.connect2x.trixnity.core.model.events.m.RelationType
import de.connect2x.trixnity.core.model.events.m.room.EncryptedMessageEventContent.MegolmEncryptedMessageEventContent
import de.connect2x.trixnity.core.model.events.m.room.MemberEventContent
import de.connect2x.trixnity.core.model.events.m.room.Membership
import de.connect2x.trixnity.core.model.events.m.room.RedactionEventContent
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.TextBased
import de.connect2x.trixnity.core.model.keys.MegolmMessageValue
import de.connect2x.trixnity.core.serialization.events.EventContentSerializerMappings
import de.connect2x.trixnity.core.serialization.events.default
import de.connect2x.trixnity.crypto.key.DeviceTrustLevel
import de.connect2x.trixnity.crypto.key.EventTrustLevel
import de.connect2x.trixnity.messenger.MatrixMessengerAccountSettingsBase
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.configureTestLogging
import de.connect2x.trixnity.messenger.continually
import de.connect2x.trixnity.messenger.coroutineDispatcher
import de.connect2x.trixnity.messenger.createTestDefaultTrixnityMessengerModules
import de.connect2x.trixnity.messenger.createTestMatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.eventually
import de.connect2x.trixnity.messenger.i18n.I18n
import de.connect2x.trixnity.messenger.testMatrixClientViewModelContext
import de.connect2x.trixnity.messenger.update
import de.connect2x.trixnity.messenger.viewmodel.UserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.EventIdOrTransactionId.Companion.EventIdOrTransactionId
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.EncryptedWaitTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.timeline
import de.connect2x.trixnity.messenger.viewmodel.util.EventReaction
import de.connect2x.trixnity.messenger.viewmodel.util.EventReactions
import de.connect2x.trixnity.messenger.viewmodel.util.GetEventReactions
import de.connect2x.trixnity.messenger.viewmodel.util.ReactionStatus
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.resetCalls
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.reflect.KClass
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(MSC4143::class)
@Suppress("NonAsciiCharacters")
class TimelineElementHolderViewModelTest {
    private val roomId = RoomId("!room1")
    private val eventId = EventId("event")
    private val usId = UserId("mimi", "localhost")
    private val aliceId = UserId("alice", "localhost")
    private val bobId = UserId("bob", "localhost")

    private val us =
        RoomUser(
            roomId,
            usId,
            usId.full,
            ClientEvent.RoomEvent.StateEvent(
                MemberEventContent(membership = Membership.JOIN),
                id = eventId,
                sender = usId,
                roomId = roomId,
                originTimestamp = 0L,
                stateKey = usId.full,
            ),
        )
    private val usUserElement = UserInfoElement(usId, name = "us", initials = "U1", image = null)

    private val alice =
        RoomUser(
            roomId,
            aliceId,
            aliceId.full,
            ClientEvent.RoomEvent.StateEvent(
                MemberEventContent(membership = Membership.JOIN),
                id = eventId,
                sender = aliceId,
                roomId = roomId,
                originTimestamp = 0L,
                stateKey = aliceId.full,
            ),
        )

    private val bob =
        RoomUser(
            roomId,
            bobId,
            bobId.full,
            ClientEvent.RoomEvent.StateEvent(
                MemberEventContent(membership = Membership.JOIN),
                id = eventId,
                sender = bobId,
                roomId = roomId,
                originTimestamp = 0L,
                stateKey = bobId.full,
            ),
        )

    val matrixClientMock = mock<MatrixClient>()
    val roomServiceMock = mock<RoomService>()
    val userServiceMock = mock<UserService>()
    val keyServiceMock = mock<KeyService>()
    val matrixClientServerApiClientMock = mock<MatrixClientServerApiClient>()
    val mediaServiceMock = mock<MediaService>()
    val roomApiClientMock = mock<RoomApiClient>()
    val getEventReactionsMock = mock<GetEventReactions>()

    val reactionsFlow = MutableStateFlow(EventReactions(setOf()))
    val roomFlow = MutableStateFlow<Room?>(Room(roomId = roomId, encrypted = false))
    val trustLevelFlow = MutableStateFlow<EventTrustLevel>(EventTrustLevel.Unauthenticated)

    val timelineEvent =
        TimelineEvent(
            event =
                MessageEvent(
                    TextBased.Text("Hi!"),
                    id = eventId,
                    sender = aliceId,
                    roomId = roomId,
                    originTimestamp = 123456789L,
                ),
            content = null,
            previousEventId = null,
            nextEventId = null,
            gap = null,
        )

    private val receipts = MutableStateFlow<Map<EventId, Set<UserId>>>(mapOf())
    private val scope = TestScope()

    private val settings = createTestMatrixMessengerSettingsHolder()
    private val serverData = MutableStateFlow(ServerData(GetVersions.Response(), GetMediaConfig.Response(), null, null))
    private val di =
        koinApplication {
                modules(
                    scope.createTestDefaultTrixnityMessengerModules(mapOf(usId to matrixClientMock), settings) +
                        listOf(module { single<GetEventReactions> { getEventReactionsMock } })
                )
            }
            .koin
    private val config by lazy { di.get<MatrixMessengerConfiguration>() }
    private val i18n by lazy { di.get<I18n>() }

    init {
        resetCalls(matrixClientMock, roomServiceMock, userServiceMock, keyServiceMock, roomApiClientMock)
        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { keyServiceMock }
                            single { EventContentSerializerMappings.default }
                        }
                    )
                }
                .koin
        every { matrixClientMock.serverData } returns serverData
        every { matrixClientMock.userId } returns usId
        every { userServiceMock.getAccountData(DirectEventContent::class, any()) } returns
            flowOf(DirectEventContent(mapOf(bobId to emptySet(), aliceId to emptySet())))
        every { userServiceMock.getAll(roomId) } returns
            flowOf(mapOf(aliceId to flowOf(alice), bobId to flowOf(bob), usId to flowOf(us)))
        every { userServiceMock.canSendEvent(roomId, any<KClass<out RoomEventContent>>()) } returns flowOf(true)
        every { userServiceMock.getById(roomId, any()) } calls
            { params ->
                val userId = params.args[1] as UserId
                flowOf(
                    RoomUser(
                        roomId,
                        userId,
                        userId.full,
                        ClientEvent.RoomEvent.StateEvent(
                            MemberEventContent(membership = Membership.JOIN),
                            id = eventId,
                            sender = userId,
                            roomId = roomId,
                            originTimestamp = 0L,
                            stateKey = userId.full,
                        ),
                    )
                )
            }
        every { roomServiceMock.getById(roomId) } returns roomFlow
        every { keyServiceMock.getTrustLevel(roomId, any<EventId>()) } returns trustLevelFlow
        every { roomServiceMock.getTimelineEventRelations(any(), any(), any()) } returns flowOf(null)
        every { roomServiceMock.getDraftMessage(any()) } returns flowOf(null)
        every { matrixClientMock.api } returns matrixClientServerApiClientMock
        every { matrixClientServerApiClientMock.room } returns roomApiClientMock
        receipts.value = mapOf()

        every {
            getEventReactionsMock.invoke(
                matrixClient = any(),
                roomId = any(),
                eventId = any(),
                initials = any(),
                maxMediaSizeInMemory = any(),
            )
        } calls { reactionsFlow }
    }

    @BeforeTest
    fun setup() {
        configureTestLogging()
        serverData.value = ServerData(GetVersions.Response(), GetMediaConfig.Response(), null, null)
        roomFlow.value = Room(roomId = roomId, encrypted = false)
        trustLevelFlow.value = EventTrustLevel.Unauthenticated
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun runTest(action: suspend TestScope.() -> Unit) =
        kotlinx.coroutines.test.runTest {
            Dispatchers.setMain(coroutineDispatcher)
            action()
        }

    @Test
    fun `isFirstInUserSequence » be true when first in a user sequence`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            (1..4).forEach { +messageEvent(sender = bobId) { text("World-$it") } }
            // should be ignored
            +MessageEvent(
                content =
                    UnknownEventContent(
                        buildJsonObject { put("dino", JsonPrimitive("yes")) },
                        EventContentBlocks(),
                        "m.dino",
                    ),
                id = EventId("dino"),
                sender = aliceId,
                roomId = roomId,
                originTimestamp = 1234,
            )
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.isFirstInUserSequence.collect() }
        eventually(100.milliseconds) { cut.isFirstInUserSequence.value shouldBe true }
    }

    @Test
    fun `isFirstInUserSequence » false when not first in a user sequence`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            (1..4).forEach { +messageEvent(sender = aliceId) { text("World-$it") } }
            // should be ignored
            +MessageEvent(
                content =
                    UnknownEventContent(
                        buildJsonObject { put("dino", JsonPrimitive("yes")) },
                        EventContentBlocks(),
                        "m.dino",
                    ),
                id = EventId("dino"),
                sender = bobId,
                roomId = roomId,
                originTimestamp = 1234,
            )
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.isFirstInUserSequence.collect() }
        eventually(100.milliseconds) { cut.isFirstInUserSequence.value shouldBe false }
    }

    @Test
    fun `isFirstInUserSequence » be true when first message follows a join by the same sender`() {
        runTest {
            every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
            timeline(roomServiceMock, roomId) {
                +stateEvent(sender = aliceId) { content = MemberEventContent(membership = Membership.JOIN) }
                +timelineEvent
            }
            val cut = cut()
            backgroundScope.launch { cut.isFirstInUserSequence.collect() }
            eventually(100.milliseconds) { cut.isFirstInUserSequence.value shouldBe true }
        }
    }

    @Test
    fun `isFirstInUserSequence » be true when a state event interrupts messages from the same sender`() {
        runTest {
            every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
            timeline(roomServiceMock, roomId) {
                +messageEvent(sender = aliceId) { text("Hi!") }
                +stateEvent(sender = aliceId) { content = MemberEventContent(membership = Membership.JOIN) }
                +timelineEvent
            }
            val cut = cut()
            backgroundScope.launch { cut.isFirstInUserSequence.collect() }
            eventually(100.milliseconds) { cut.isFirstInUserSequence.value shouldBe true }
        }
    }

    @Test
    fun `showSender » be true when first in a user sequence`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            +messageEvent(sender = bobId) { text("Hi!") }
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.showSender.collect() }
        eventually(100.milliseconds) { cut.showSender.value shouldBe true }
    }

    @Test
    fun `showSender » be true when state event before`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            +messageEvent(sender = aliceId) { text("Hi!") }
            +stateEvent(sender = aliceId) { content = MemberEventContent(membership = Membership.JOIN) }
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.showSender.collect() }
        eventually(100.milliseconds) { cut.showSender.value shouldBe true }
    }

    @Test
    fun `showSender » false when not first in a user sequence`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { userServiceMock.getAll(roomId) } returns flowOf(mapOf(aliceId to flowOf(alice)))
        timeline(roomServiceMock, roomId) {
            +messageEvent(sender = aliceId) { text("Hello!") }
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.showSender.collect() }
        eventually(100.milliseconds) { cut.showSender.value shouldBe false }
    }

    @Test
    fun `showSender » be false when we are the sender`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { userServiceMock.getAll(roomId) } returns flowOf(mapOf(bobId to flowOf(bob), usId to flowOf(us)))
        val ourTimelineEvent = timelineEvent.copy(event = (timelineEvent.event as MessageEvent).copy(sender = usId))
        timeline(roomServiceMock, roomId) {
            +messageEvent(sender = bobId) { text("Hi!") }
            +ourTimelineEvent
        }
        val cut = cut(timelineEvent = ourTimelineEvent)
        backgroundScope.launch { cut.showSender.collect() }
        eventually(100.milliseconds) { cut.showSender.value shouldBe false }
    }

    @Test
    fun `showSender » be false when room is direct`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { userServiceMock.getAccountData(DirectEventContent::class, any()) } returns
            flowOf(DirectEventContent(mapOf(aliceId to emptySet())))
        val timeline =
            timeline(roomServiceMock, roomId) {
                +messageEvent(sender = aliceId) { text("Hello!") }
                +timelineEvent
                +messageEvent(sender = usId) { text("Hello!") }
            }

        val cut = cut()
        backgroundScope.launch { cut.showSender.collect() }
        timeline.room.update { it.copy(isDirect = true) }
        eventually(100.milliseconds) { cut.showSender.value shouldBe false }
    }

    @Test
    fun `isSent » should be false when outbox contains replaced element`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns
            flowOf(
                listOf(
                    flowOf(
                        RoomOutboxMessage(
                            roomId = roomId,
                            transactionId = "",
                            createdAt = Instant.DISTANT_PAST,
                            content =
                                object : MessageEventContent {
                                    override val relatesTo: RelatesTo = RelatesTo.Replace(eventId = eventId)
                                    override val externalUrl: String? = null
                                    override val mentions: Mentions? = null

                                    override fun copyWith(relatesTo: RelatesTo?): MessageEventContent = this
                                },
                        )
                    )
                )
            )
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        backgroundScope.launch { cut.isSent.collect() }
        delay(100.milliseconds)
        cut.isSent.value shouldBe false
    }

    @Test
    fun `isSent » should be true when outbox element is sent`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns
            flowOf(
                listOf(
                    flowOf(
                        RoomOutboxMessage(
                            roomId = roomId,
                            transactionId = "",
                            createdAt = Instant.DISTANT_PAST,
                            sentAt = Instant.DISTANT_PAST,
                            content =
                                object : MessageEventContent {
                                    override val relatesTo: RelatesTo = RelatesTo.Replace(eventId = eventId)
                                    override val externalUrl: String? = null
                                    override val mentions: Mentions? = null

                                    override fun copyWith(relatesTo: RelatesTo?): MessageEventContent = this
                                },
                        )
                    )
                )
            )
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        backgroundScope.launch { cut.isSent.collect() }
        delay(100.milliseconds)
        cut.isSent.value shouldBe true
    }

    @Test
    fun `isSent » should be true when outbox is empty`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        backgroundScope.launch { cut.isSent.collect() }
        delay(100.milliseconds)
        cut.isSent.value shouldBe true
    }

    @Test
    fun `isRead » should use latest replacement`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val replaceEventId = EventId("replace")
        val replacement = MutableStateFlow<Map<EventId, Flow<TimelineEventRelation?>>?>(null)
        every { roomServiceMock.getTimelineEventRelations(roomId, eventId, RelationType.Replace) } returns replacement
        val timeline = timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        receipts.value = mapOf(eventId to setOf(bobId))
        backgroundScope.launch { cut.isRead.collect() }
        eventually(100.milliseconds) { cut.isRead.value shouldBe true }
        timeline.addEvents {
            +TimelineEvent(
                event =
                    MessageEvent(
                        TextBased.Text("Hi (edit)!"),
                        id = replaceEventId,
                        sender = aliceId,
                        roomId = roomId,
                        originTimestamp = 123456789L,
                    ),
                previousEventId = null,
                nextEventId = null,
                gap = null,
            )
        }
        replacement.value =
            mapOf(
                replaceEventId to flowOf(TimelineEventRelation(roomId, replaceEventId, RelationType.Replace, eventId))
            )
        eventually(100.milliseconds) { cut.isRead.value shouldBe false }
    }

    @Test
    fun `showBigGapBefore » be true when first in a user sequence`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            +messageEvent(sender = bobId, sentAt = Instant.fromEpochMilliseconds(timelineEvent.originTimestamp)) {
                text("Hi!")
            }
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.showBigGapBefore.collect() }
        eventually(100.milliseconds) { cut.showBigGapBefore.value shouldBe true }
    }

    @Test
    fun `showBigGapBefore » false when not first in a user sequence`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            +messageEvent(sender = aliceId, sentAt = Instant.fromEpochMilliseconds(timelineEvent.originTimestamp)) {
                text("Hi!")
            }
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.showBigGapBefore.collect() }
        eventually(100.milliseconds) { cut.showBigGapBefore.value shouldBe false }
    }

    @Test
    fun `showBigGapBefore » be true when time gap is large enough`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            +messageEvent(
                sender = aliceId,
                sentAt =
                    Instant.fromEpochMilliseconds(timelineEvent.originTimestamp) -
                        config.showBigGapBeforeThreshold -
                        1.seconds,
            ) {
                text("Hi!")
            }
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.showBigGapBefore.collect() }
        eventually(100.milliseconds) { cut.showBigGapBefore.value shouldBe true }
    }

    @Test
    fun `showBigGapBefore » be false when time gap is not large enough`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) {
            +messageEvent(
                sender = aliceId,
                sentAt = Instant.fromEpochMilliseconds(timelineEvent.originTimestamp) - config.showBigGapBeforeThreshold,
            ) {
                text("Hi!")
            }
            +timelineEvent
        }
        val cut = cut()
        backgroundScope.launch { cut.showBigGapBefore.collect() }
        eventually(100.milliseconds) { cut.showBigGapBefore.value shouldBe false }
    }

    @Test
    fun `showUnreadMarker » show the unread marker when event is set`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline =
            timeline(roomServiceMock, roomId) {
                +messageEvent(sender = aliceId) { text("Hi!") }
                +messageEvent(sender = bobId) { text("Hi!") }
            }
        val cut = cut(eventId = EventId("0"))
        backgroundScope.launch { cut.showUnreadMarker.collect() }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
        timeline.fullyReadEventIndex.value = 0
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe true }
    }

    @Test
    fun `showUnreadMarker » show the unread marker when subsequent event is added`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline = timeline(roomServiceMock, roomId) { +messageEvent(sender = aliceId) { text("Hi!") } }
        val cut = cut(eventId = EventId("0"))
        timeline.fullyReadEventIndex.value = 0
        backgroundScope.launch { cut.showUnreadMarker.collect() }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
        timeline.addEvents { +messageEvent(sender = bobId) { text("Hi!") } }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe true }
    }

    @Test
    fun `showUnreadMarker » not show the unread marker when subsequent event is added but by us`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline = timeline(roomServiceMock, roomId) { +messageEvent(sender = aliceId) { text("Hi!") } }
        val cut = cut(eventId = EventId("0"))
        timeline.fullyReadEventIndex.value = 0
        backgroundScope.launch { cut.showUnreadMarker.collect() }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
        timeline.addEvents { +messageEvent(sender = usId) { text("Hi!") } }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
    }

    @Test
    fun `showUnreadMarker » remove the unread marker when marker removed`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline =
            timeline(roomServiceMock, roomId) {
                +messageEvent(sender = aliceId) { text("Hi!") }
                +messageEvent(sender = bobId) { text("Hi!") }
            }
        val cut = cut(eventId = EventId("0"))
        timeline.fullyReadEventIndex.value = 0
        backgroundScope.launch { cut.showUnreadMarker.collect() }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe true }
        timeline.fullyReadEventIndex.value = 1
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
    }

    @Test
    fun `showUnreadMarker » not show the unread marker when no subsequent event`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline = timeline(roomServiceMock, roomId) { +messageEvent(sender = aliceId) { text("Hi!") } }
        val cut = cut(eventId = EventId("0"))
        timeline.fullyReadEventIndex.value = 0
        backgroundScope.launch { cut.showUnreadMarker.collect() }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
    }

    @Test
    fun `showUnreadMarker » not show the unread marker when none of the next events is supported`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline = timeline(roomServiceMock, roomId) { +messageEvent(sender = aliceId) { text("Hi!") } }
        val cut = cut(eventId = EventId("0"))
        timeline.fullyReadEventIndex.value = 0
        backgroundScope.launch { cut.showUnreadMarker.collect() }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
        timeline.addEvents {
            // should be ignored
            +MessageEvent(
                content =
                    UnknownEventContent(
                        buildJsonObject { put("dino", JsonPrimitive("yes")) },
                        EventContentBlocks(),
                        "m.dino",
                    ),
                id = EventId("dino"),
                sender = bobId,
                roomId = roomId,
                originTimestamp = 1234,
            )
        }
        eventually(100.milliseconds) { cut.showUnreadMarker.value shouldBe false }
    }

    @Test
    fun `element » shortly wait for decryption before create wait view model`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline =
            timeline(roomServiceMock, roomId) {
                +MessageEvent(
                    content =
                        MegolmEncryptedMessageEventContent(MegolmMessageValue("ciphertext"), sessionId = "sessionId"),
                    id = eventId,
                    sender = aliceId,
                    roomId = roomId,
                    originTimestamp = 1234,
                )
            }
        val event = timeline.eventsInStore.value[0]
        val eventHolder = cut(timelineEvent = event.value, timelineEventFlow = event)
        backgroundScope.launch { eventHolder.element.collect() }
        val eventElement = eventHolder.element
        delay(499.milliseconds)
        eventElement.value shouldBe null
        delay(2.milliseconds)
        eventElement.value.shouldBeInstanceOf<EncryptedWaitTimelineElementViewModel>()
    }

    @Test
    fun `element » shortly wait for decryption and create view model when successful`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        var timelineEvent: MutableStateFlow<TimelineEvent>? = null
        timeline(roomServiceMock, roomId) {
            timelineEvent =
                +MessageEvent(
                    content =
                        MegolmEncryptedMessageEventContent(MegolmMessageValue("ciphertext"), sessionId = "sessionId"),
                    id = eventId,
                    sender = aliceId,
                    roomId = roomId,
                    originTimestamp = 1234,
                )
        }
        requireNotNull(timelineEvent)
        val eventHolder = cut(timelineEvent = timelineEvent.value, timelineEventFlow = timelineEvent)
        backgroundScope.launch { eventHolder.element.collect() }
        val eventElement = eventHolder.element
        delay(20.milliseconds)
        eventElement.value shouldBe null
        timelineEvent.update { it.copy(content = Result.success(TextBased.Text("dino!"))) }

        delay(2.milliseconds)
        eventElement.value.shouldBeInstanceOf<RoomMessageTimelineElementViewModel.TextBased.Text>()
    }

    @Test
    fun `element » not create a new viewModel when a new message is sent afterwards`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timeline =
            timeline(roomServiceMock, roomId) { +messageEvent(sender = aliceId) { text("Don't change my viewModel!") } }
        val event = timeline.eventsInStore.value[0]
        val eventHolder = cut(timelineEvent = event.value, timelineEventFlow = event)
        backgroundScope.launch { eventHolder.element.collect() }
        val eventElement = eventHolder.element
        eventually(3.seconds) {
            eventElement.value.shouldBeInstanceOf<RoomMessageTimelineElementViewModel.TextBased.Text>()
        }
        val currentViewModel = eventElement.value
        timeline.addEvents {
            +messageEvent(sender = bobId) { text("This shouldn't change the former messages viewModel") }
        }
        continually(2.seconds) { eventElement.value shouldBeSameInstanceAs currentViewModel }
    }

    @Test
    fun `isReplaced » ignoreReplacedEvents is false » should be false`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut(eventId = eventId, ignoreReplacedEvents = false)
        backgroundScope.launch { cut.isReplaced.collect() }
        eventually(100.milliseconds) { cut.isReplaced.value shouldBe false }
    }

    @Test
    fun `isReplaced » should be true when new content in outbox`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns
            flowOf(
                listOf(
                    flowOf(
                        RoomOutboxMessage(
                            roomId = roomId,
                            transactionId = "",
                            createdAt = Instant.DISTANT_PAST,
                            content =
                                object : MessageEventContent {
                                    override val relatesTo: RelatesTo =
                                        RelatesTo.Replace(eventId = eventId, newContent = TextBased.Text("edit"))
                                    override val externalUrl: String? = null
                                    override val mentions: Mentions? = null

                                    override fun copyWith(relatesTo: RelatesTo?): MessageEventContent = this
                                },
                        )
                    )
                )
            )
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut(eventId = eventId)
        backgroundScope.launch { cut.isReplaced.collect() }
        eventually(100.milliseconds) { cut.isReplaced.value shouldBe true }
    }

    @Test
    fun `isReplaced » should be false when new content in outbox is redaction`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns
            flowOf(
                listOf(
                    flowOf(
                        RoomOutboxMessage(
                            roomId = roomId,
                            transactionId = "",
                            createdAt = Instant.DISTANT_PAST,
                            content = RedactionEventContent(eventId),
                        )
                    )
                )
            )
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut(eventId = eventId)
        backgroundScope.launch { cut.isReplaced.collect() }
        eventually(100.milliseconds) { cut.isReplaced.value shouldBe false }
    }

    @Test
    fun `isReplaced » should be true when replaced`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { roomServiceMock.getTimelineEventRelations(roomId, eventId, RelationType.Replace) } returns
            flowOf(
                mapOf(
                    EventId("0") to flowOf(TimelineEventRelation(roomId, EventId("0"), RelationType.Replace, eventId))
                )
            )
        timeline(roomServiceMock, roomId) {
            +timelineEvent
            +messageEvent(sender = aliceId) { text("edit") }
        }
        val cut = cut(eventId = eventId)
        backgroundScope.launch { cut.isReplaced.collect() }
        eventually(100.milliseconds) { cut.isReplaced.value shouldBe true }
    }

    @Test
    fun `errorIfReplaced » should show an error when sendError of replacing event is not null`() = runTest {
        val sendError = RoomOutboxMessage.SendError.Unknown(ErrorResponse.Unknown("Too large"))
        every { roomServiceMock.getOutbox(roomId) } returns
            flowOf(
                listOf(
                    flowOf(
                        RoomOutboxMessage(
                            roomId,
                            "0",
                            TextBased.Text("", relatesTo = RelatesTo.Replace(eventId)),
                            createdAt = Clock.System.now(),
                            sendError = sendError,
                        )
                    )
                )
            )
        every { roomServiceMock.getTimelineEventRelations(roomId, eventId, RelationType.Replace) } returns
            flowOf(mapOf())
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut(eventId = eventId)
        cut.sendError.launchIn(backgroundScope)
        eventually(100.milliseconds) { cut.sendError.value shouldNotBe null }
    }

    @Test
    fun `redact » should redact via warning if enabled`() = runTest {
        settings.create(usId, MatrixMessengerAccountSettingsBase.withConfigDefaults(null, config))
        settings.update<MatrixMessengerAccountSettingsBase>(usId) { it.copy(redactionWarningIsEnabled = true) }
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { userServiceMock.getAll(roomId) } returns flowOf(mapOf())
        var redactCalled = false
        everySuspend { roomApiClientMock.redactEvent(any(), any(), txnId = any()) } calls
            {
                redactCalled = true
                Result.success(it.args[1] as EventId)
            }
        every { userServiceMock.canRedactEvent(any(), any()) } returns flowOf(true)
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        delay(100.milliseconds)
        cut.redact()
        eventually(100.milliseconds) { cut.showRedactionWarning.value shouldBe true }
        continually(100.milliseconds) { redactCalled shouldBe false }
        cut.acceptRedactionWarning()
        eventually(100.milliseconds) { redactCalled shouldBe true }
    }

    @Test
    fun `redact » should redact directly when no warning is enabled`() = runTest {
        settings.create(usId, MatrixMessengerAccountSettingsBase.withConfigDefaults(null, config))
        settings.update<MatrixMessengerAccountSettingsBase>(usId) { it.copy(redactionWarningIsEnabled = false) }
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { userServiceMock.getAll(roomId) } returns flowOf(mapOf())
        var redactCalled = false
        everySuspend { roomApiClientMock.redactEvent(any(), any(), txnId = any()) } calls
            {
                redactCalled = true
                Result.success(it.args[1] as EventId)
            }
        every { userServiceMock.canRedactEvent(any(), any()) } returns flowOf(true)
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        delay(100.milliseconds)
        cut.redact()
        continually(100.milliseconds) { cut.showRedactionWarning.value shouldBe false }
        eventually(100.milliseconds) { redactCalled shouldBe true }
    }

    @Test
    fun `redact » should redact using outbox when homeserver supports v1 18`() = runTest {
        settings.create(usId, MatrixMessengerAccountSettingsBase.withConfigDefaults(null, config))
        settings.update<MatrixMessengerAccountSettingsBase>(usId) { it.copy(redactionWarningIsEnabled = false) }
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { userServiceMock.getAll(roomId) } returns flowOf(mapOf())
        serverData.value =
            ServerData(
                versions = GetVersions.Response(listOf("v1.18")),
                mediaConfig = GetMediaConfig.Response(),
                capabilities = null,
                auth = null,
            )
        var oldRedactCalled = false
        var newRedactCalled = false
        everySuspend { roomApiClientMock.redactEvent(any(), any(), txnId = any()) } calls
            {
                oldRedactCalled = true
                Result.success(it.args[1] as EventId)
            }
        everySuspend { roomServiceMock.sendMessage(any(), any(), any()) } calls
            {
                newRedactCalled = true
                "t1"
            }
        every { userServiceMock.canRedactEvent(any(), any()) } returns flowOf(true)
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        delay(100.milliseconds)
        cut.redact()
        continually(100.milliseconds) { cut.showRedactionWarning.value shouldBe false }
        eventually(100.milliseconds) {
            oldRedactCalled shouldBe false
            newRedactCalled shouldBe true
        }
    }

    @Test
    fun `redact » should redact using outbox when homeserver supports msc4169`() = runTest {
        settings.create(usId, MatrixMessengerAccountSettingsBase.withConfigDefaults(null, config))
        settings.update<MatrixMessengerAccountSettingsBase>(usId) { it.copy(redactionWarningIsEnabled = false) }
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        every { userServiceMock.getAll(roomId) } returns flowOf(mapOf())
        serverData.value =
            ServerData(
                versions = GetVersions.Response(listOf(), unstableFeatures = mapOf("com.beeper.msc4169" to true)),
                mediaConfig = GetMediaConfig.Response(),
                capabilities = null,
                auth = null,
            )
        var oldRedactCalled = false
        var newRedactCalled = false
        everySuspend { roomApiClientMock.redactEvent(any(), any(), txnId = any()) } calls
            {
                oldRedactCalled = true
                Result.success(it.args[1] as EventId)
            }
        everySuspend { roomServiceMock.sendMessage(any(), any(), any()) } calls
            {
                newRedactCalled = true
                "t1"
            }
        every { userServiceMock.canRedactEvent(any(), any()) } returns flowOf(true)
        timeline(roomServiceMock, roomId) { +timelineEvent }
        val cut = cut()
        delay(100.milliseconds)
        cut.redact()
        continually(100.milliseconds) { cut.showRedactionWarning.value shouldBe false }
        eventually(100.milliseconds) {
            oldRedactCalled shouldBe false
            newRedactCalled shouldBe true
        }
    }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun `removeReaction » reaction not present » should do nothing`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) { +timelineEvent }
        var removedMessage: EventIdOrTransactionId? = null
        everySuspend { roomServiceMock.cancelSendMessage(roomId, any()) } calls
            {
                removedMessage = EventIdOrTransactionId(it.args[1] as String)
            }
        everySuspend { roomServiceMock.sendMessage(roomId, any(), any()) } calls
            {
                val content =
                    MessageBuilder(roomId, roomServiceMock, mediaServiceMock, aliceId)
                        .build(it.args[2] as (suspend MessageBuilder.() -> Unit))
                removedMessage = (content as? RedactionEventContent)?.redacts?.let { EventIdOrTransactionId(it) }
                "Not relevant"
            }
        everySuspend { roomApiClientMock.redactEvent(roomId, any(), any(), any()) } calls
            {
                val eventId = it.args[1] as EventId
                removedMessage = EventIdOrTransactionId(eventId)
                Result.success(eventId)
            }

        val cut = cut()
        backgroundScope.launch { cut.reactions.collect() }

        delay(100.milliseconds)

        cut.removeReaction("🧌")

        delay(100.milliseconds)

        cut.removeReaction("🧌")
        delay(100.milliseconds)
        removedMessage shouldBe null
    }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun `removeReaction » target TransactionId » should cancel sending message`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) { +timelineEvent }
        reactionsFlow.value =
            EventReactions(
                setOf(
                    EventReaction(
                        value = "🧌",
                        sender = usUserElement,
                        eventOrTransactionId = EventIdOrTransactionId("123"),
                        status = ReactionStatus.Sent,
                    )
                )
            )

        var removedMessage: EventIdOrTransactionId? = null
        var removedFromOutbox = false
        everySuspend { roomServiceMock.cancelSendMessage(roomId, any()) } calls
            {
                removedMessage = EventIdOrTransactionId(it.args[1] as String)
                removedFromOutbox = true
            }
        everySuspend { roomServiceMock.sendMessage(roomId, any(), any()) } calls
            {
                val content =
                    MessageBuilder(roomId, roomServiceMock, mediaServiceMock, aliceId)
                        .build(it.args[2] as (suspend MessageBuilder.() -> Unit))
                removedMessage = (content as? RedactionEventContent)?.redacts?.let { EventIdOrTransactionId(it) }
                "Not relevant"
            }
        everySuspend { roomApiClientMock.redactEvent(roomId, any(), any(), any()) } calls
            {
                val eventId = it.args[1] as EventId
                removedMessage = EventIdOrTransactionId(eventId)
                Result.success(eventId)
            }

        val cut = cut()
        backgroundScope.launch { cut.reactions.collect() }

        delay(100.milliseconds)

        cut.removeReaction("🧌")

        delay(100.milliseconds)

        removedMessage shouldBe EventIdOrTransactionId("123")
        removedFromOutbox shouldBe true
    }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun `removeReaction » target EventId and server version is old » should call legacy redactEvent`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        timeline(roomServiceMock, roomId) { +timelineEvent }
        reactionsFlow.value =
            EventReactions(
                setOf(
                    EventReaction(
                        value = "🧌",
                        sender = usUserElement,
                        eventOrTransactionId = EventIdOrTransactionId(EventId("123")),
                        status = ReactionStatus.Sent,
                    )
                )
            )

        var removedMessage: EventIdOrTransactionId? = null
        var removedOld = false
        everySuspend { roomServiceMock.cancelSendMessage(roomId, any()) } calls
            {
                removedMessage = EventIdOrTransactionId(it.args[1] as String)
            }
        everySuspend { roomServiceMock.sendMessage(roomId, any(), any()) } calls
            {
                val content =
                    MessageBuilder(roomId, roomServiceMock, mediaServiceMock, aliceId)
                        .build(it.args[2] as (suspend MessageBuilder.() -> Unit))
                removedMessage = (content as? RedactionEventContent)?.redacts?.let { EventIdOrTransactionId(it) }
                "Not relevant"
            }
        everySuspend { roomApiClientMock.redactEvent(roomId, any(), any(), any()) } calls
            {
                val eventId = it.args[1] as EventId
                removedMessage = EventIdOrTransactionId(eventId)
                removedOld = true
                Result.success(eventId)
            }

        val cut = cut()
        backgroundScope.launch { cut.reactions.collect() }

        delay(100.milliseconds)

        cut.removeReaction("🧌")

        delay(100.milliseconds)

        removedMessage shouldBe EventIdOrTransactionId(EventId("123"))
        removedOld shouldBe true
    }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun `removeReaction » target EventId and server version supports v1 18 » should send outbox redaction message`() =
        runTest {
            every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
            timeline(roomServiceMock, roomId) { +timelineEvent }
            reactionsFlow.value =
                EventReactions(
                    setOf(
                        EventReaction(
                            value = "🧌",
                            sender = usUserElement,
                            eventOrTransactionId = EventIdOrTransactionId(EventId("123")),
                            status = ReactionStatus.Sent,
                        )
                    )
                )
            serverData.value =
                ServerData(
                    versions = GetVersions.Response(listOf("v1.18")),
                    mediaConfig = GetMediaConfig.Response(),
                    capabilities = null,
                    auth = null,
                )

            var removedMessage: EventIdOrTransactionId? = null
            var removedNew = false
            everySuspend { roomServiceMock.cancelSendMessage(roomId, any()) } calls
                {
                    removedMessage = EventIdOrTransactionId(it.args[1] as String)
                }
            everySuspend { roomServiceMock.sendMessage(roomId, any(), any()) } calls
                {
                    println(it.args[2] as (suspend MessageBuilder.() -> Unit))
                    val content =
                        MessageBuilder(roomId, roomServiceMock, mediaServiceMock, aliceId)
                            .build(it.args[2] as (suspend MessageBuilder.() -> Unit))
                    removedMessage = (content as? RedactionEventContent)?.redacts?.let { EventIdOrTransactionId(it) }
                    removedNew = true
                    "Not relevant"
                }
            everySuspend { roomApiClientMock.redactEvent(roomId, any(), any(), any()) } calls
                {
                    val eventId = it.args[1] as EventId
                    removedMessage = EventIdOrTransactionId(eventId)
                    Result.success(eventId)
                }

            val cut = cut()
            backgroundScope.launch { cut.reactions.collect() }

            delay(100.milliseconds)

            cut.removeReaction("🧌")

            delay(100.milliseconds)

            removedMessage shouldBe EventIdOrTransactionId(EventId("123"))
            removedNew shouldBe true
        }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun `removeReaction » target EventId and server version supports msc4169 » should send outbox redaction message`() =
        runTest {
            every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
            timeline(roomServiceMock, roomId) { +timelineEvent }
            reactionsFlow.value =
                EventReactions(
                    setOf(
                        EventReaction(
                            value = "🧌",
                            sender = usUserElement,
                            eventOrTransactionId = EventIdOrTransactionId(EventId("123")),
                            status = ReactionStatus.Sent,
                        )
                    )
                )
            serverData.value =
                ServerData(
                    versions = GetVersions.Response(listOf(), unstableFeatures = mapOf("com.beeper.msc4169" to true)),
                    mediaConfig = GetMediaConfig.Response(),
                    capabilities = null,
                    auth = null,
                )

            var removedMessage: EventIdOrTransactionId? = null
            var removedNew = false
            everySuspend { roomServiceMock.cancelSendMessage(roomId, any()) } calls
                {
                    removedMessage = EventIdOrTransactionId(it.args[1] as String)
                }
            everySuspend { roomServiceMock.sendMessage(roomId, any(), any()) } calls
                {
                    println(it.args[2] as (suspend MessageBuilder.() -> Unit))
                    val content =
                        MessageBuilder(roomId, roomServiceMock, mediaServiceMock, aliceId)
                            .build(it.args[2] as (suspend MessageBuilder.() -> Unit))
                    removedMessage = (content as? RedactionEventContent)?.redacts?.let { EventIdOrTransactionId(it) }
                    removedNew = true
                    "Not relevant"
                }
            everySuspend { roomApiClientMock.redactEvent(roomId, any(), any(), any()) } calls
                {
                    val eventId = it.args[1] as EventId
                    removedMessage = EventIdOrTransactionId(eventId)
                    Result.success(eventId)
                }

            val cut = cut()
            backgroundScope.launch { cut.reactions.collect() }

            delay(100.milliseconds)

            cut.removeReaction("🧌")

            delay(100.milliseconds)

            removedMessage shouldBe EventIdOrTransactionId(EventId("123"))
            removedNew shouldBe true
        }

    @Test
    fun `trustState should reflect Unauthenticated and room encryption state`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timelineMock = timeline(roomServiceMock, roomId) { +timelineEvent }

        val cut = cut()
        backgroundScope.launch { cut.trustState.collect() }

        eventually(1.seconds) { cut.trustState.value shouldBe TrustState.Neutral }

        timelineMock.room.value = Room(roomId = roomId, encrypted = true)
        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustUnencrypted())
        }
    }

    @Test
    fun `trustState should resolve Creator UnauthenticatedBackup and Unknown trust levels`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timelineMock = timeline(roomServiceMock, roomId) { +timelineEvent }
        timelineMock.room.value = Room(roomId = roomId, encrypted = true)

        val cut = cut()
        backgroundScope.launch { cut.trustState.collect() }

        trustLevelFlow.value = EventTrustLevel.Creator(DeviceTrustLevel.CrossSigned(verified = true))
        eventually(1.seconds) { cut.trustState.value shouldBe TrustState.Neutral }

        trustLevelFlow.value = EventTrustLevel.Creator(DeviceTrustLevel.Valid(verified = false))
        eventually(1.seconds) { cut.trustState.value shouldBe TrustState.Neutral }

        trustLevelFlow.value = EventTrustLevel.Creator(DeviceTrustLevel.NotCrossSigned)
        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustSenderNotCrossSigned())
        }

        trustLevelFlow.value = EventTrustLevel.Creator(DeviceTrustLevel.Blocked)
        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustSenderBlocked())
        }

        trustLevelFlow.value = EventTrustLevel.Creator(DeviceTrustLevel.Invalid("bad key"))
        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustSenderUnknown())
        }

        trustLevelFlow.value = EventTrustLevel.Creator(DeviceTrustLevel.Unknown)
        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustSenderUnknown())
        }

        trustLevelFlow.value = EventTrustLevel.UnauthenticatedBackup(DeviceTrustLevel.CrossSigned(verified = true))
        eventually(1.seconds) { cut.trustState.value shouldBe TrustState.Backup }

        trustLevelFlow.value = EventTrustLevel.UnauthenticatedBackup(DeviceTrustLevel.NotCrossSigned)
        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustSenderNotCrossSigned())
        }

        trustLevelFlow.value = EventTrustLevel.Unknown
        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustSenderUnknown())
        }
    }

    @Test
    fun `trustState should resolve Shared trust levels and forwarding senders`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timelineMock = timeline(roomServiceMock, roomId) { +timelineEvent }
        timelineMock.room.value = Room(roomId = roomId, encrypted = true)
        every { userServiceMock.getById(roomId, aliceId) } returns flowOf(alice.copy(name = "Alice"))
        every { userServiceMock.getById(roomId, bobId) } returns flowOf(bob.copy(name = bobId.full))

        val aliceInfo = UserInfoElement(userId = aliceId, name = "Alice", initials = "A")
        val bobInfo = UserInfoElement(userId = bobId, name = bobId.full, initials = "@")
        val aliceDev1 = EventTrustLevel.Shared.Sender(aliceId, "DEV1")
        val aliceDev2 = EventTrustLevel.Shared.Sender(aliceId, "DEV2")
        val bobDev = EventTrustLevel.Shared.Sender(bobId, "DEV3")

        val cut = cut()
        backgroundScope.launch { cut.trustState.collect() }

        // Untrusted original sender takes precedence over sharing senders
        trustLevelFlow.value =
            EventTrustLevel.Shared(
                senderTrustLevel = DeviceTrustLevel.Blocked,
                sharingTrustLevels = mapOf(aliceDev1 to DeviceTrustLevel.CrossSigned(true)),
            )
        eventually(1.seconds) {
            cut.trustState.value shouldBe
                TrustState.Warning(message = i18n.timelineElementTrustSenderBlocked(), senders = null)
        }

        // Empty sharing senders -> Warning without senders
        trustLevelFlow.value =
            EventTrustLevel.Shared(
                senderTrustLevel = DeviceTrustLevel.CrossSigned(true),
                sharingTrustLevels = emptyMap(),
            )
        eventually(1.seconds) {
            cut.trustState.value shouldBe
                TrustState.Warning(message = i18n.timelineElementTrustSenderUnknown(), senders = null)
        }

        // Highest trust level among sharing senders is CrossSigned/Valid -> Shared with deduplicated senders
        trustLevelFlow.value =
            EventTrustLevel.Shared(
                senderTrustLevel = DeviceTrustLevel.CrossSigned(true),
                sharingTrustLevels =
                    mapOf(
                        aliceDev1 to DeviceTrustLevel.CrossSigned(true),
                        aliceDev2 to DeviceTrustLevel.Valid(false),
                        bobDev to DeviceTrustLevel.Blocked,
                    ),
            )
        eventually(1.seconds) { cut.trustState.value shouldBe TrustState.Shared(senders = listOf(aliceInfo, bobInfo)) }

        // Highest trust level is Unknown over Blocked -> Warning with senders
        trustLevelFlow.value =
            EventTrustLevel.Shared(
                senderTrustLevel = DeviceTrustLevel.CrossSigned(true),
                sharingTrustLevels = mapOf(aliceDev1 to DeviceTrustLevel.Unknown, bobDev to DeviceTrustLevel.Blocked),
            )
        eventually(1.seconds) {
            cut.trustState.value shouldBe
                TrustState.Warning(
                    message = i18n.timelineElementTrustSharedUnknown(),
                    senders = listOf(aliceInfo, bobInfo),
                )
        }

        // Highest trust level is NotCrossSigned over Blocked -> Warning with senders
        trustLevelFlow.value =
            EventTrustLevel.Shared(
                senderTrustLevel = DeviceTrustLevel.CrossSigned(true),
                sharingTrustLevels =
                    mapOf(aliceDev1 to DeviceTrustLevel.NotCrossSigned, bobDev to DeviceTrustLevel.Blocked),
            )
        eventually(1.seconds) {
            cut.trustState.value shouldBe
                TrustState.Warning(
                    message = i18n.timelineElementTrustSharedNotCrossSigned(),
                    senders = listOf(aliceInfo, bobInfo),
                )
        }

        // Only Blocked sharing sender -> Warning with senders
        trustLevelFlow.value =
            EventTrustLevel.Shared(
                senderTrustLevel = DeviceTrustLevel.CrossSigned(true),
                sharingTrustLevels = mapOf(aliceDev1 to DeviceTrustLevel.Blocked),
            )
        eventually(1.seconds) {
            cut.trustState.value shouldBe
                TrustState.Warning(message = i18n.timelineElementTrustSharedBlocked(), senders = listOf(aliceInfo))
        }
    }

    @Test
    fun `trustState should be Neutral for redacted events in encrypted rooms`() = runTest {
        every { roomServiceMock.getOutbox(roomId) } returns flowOf(listOf())
        val timelineEventFlow = MutableStateFlow(timelineEvent)
        val timelineMock = timeline(roomServiceMock, roomId) { +timelineEvent }
        timelineMock.room.value = Room(roomId = roomId, encrypted = true)

        val cut = cut(timelineEventFlow = timelineEventFlow)
        backgroundScope.launch { cut.trustState.collect() }

        eventually(1.seconds) {
            cut.trustState.value shouldBe TrustState.Warning(message = i18n.timelineElementTrustUnencrypted())
        }

        val redactedContent = RedactedMessageEventContentImpl("m.room.encrypted")
        timelineEventFlow.value =
            TimelineEvent(
                event =
                    MessageEvent(
                        content = redactedContent,
                        id = eventId,
                        sender = aliceId,
                        roomId = roomId,
                        originTimestamp = 0L,
                    ),
                content = Result.success(redactedContent),
                previousEventId = null,
                nextEventId = null,
                gap = null,
            )

        eventually(1.seconds) { cut.trustState.value shouldBe TrustState.Neutral }
    }

    private fun TestScope.cut(
        timelineEvent: TimelineEvent = this@TimelineElementHolderViewModelTest.timelineEvent,
        timelineEventFlow: Flow<TimelineEvent>? = null,
        eventId: EventId = timelineEvent.eventId,
        ignoreReplacedEvents: Boolean = true,
    ): TimelineElementHolderViewModel {
        every { roomServiceMock.getTimelineEvent(roomId, eventId) } returns flowOf(timelineEvent)
        return TimelineElementHolderViewModelImpl(
            viewModelContext = testMatrixClientViewModelContext(di = di, userId = usId),
            key = "$roomId-$eventId",
            roomId = roomId,
            eventId = eventId,
            senderUserId = timelineEvent.sender,
            formattedDate = "01.01.2000",
            formattedTime = "07:24",
            showUnreadMarker =
                roomServiceMock.getAccountData(roomId, FullyReadEventContent::class).map { it?.eventId == eventId },
            showLoadingIndicatorBefore = flowOf(false),
            showLoadingIndicatorAfter = flowOf(false),
            ignoreReplacedEvents = ignoreReplacedEvents,
            getReceipts = { receipts },
            timelineEventFlow = timelineEventFlow ?: flowOf(timelineEvent),
            onMessageReplace = mock(),
            onMessageReply = mock(),
            onMessageReport = mock(),
            onOpenMention = mock(),
            onOpenMetadata = mock(),
            jumpTo = { _, _ -> },
        )
    }
}
