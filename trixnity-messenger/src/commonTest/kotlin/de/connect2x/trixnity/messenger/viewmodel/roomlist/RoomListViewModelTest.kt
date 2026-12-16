package de.connect2x.trixnity.messenger.viewmodel.roomlist

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import de.connect2x.trixnity.client.MatrixClient
import de.connect2x.trixnity.client.key.KeyService
import de.connect2x.trixnity.client.notification.NotificationService
import de.connect2x.trixnity.client.room.RoomService
import de.connect2x.trixnity.client.rtc.RtcService
import de.connect2x.trixnity.client.store.Room
import de.connect2x.trixnity.client.store.RoomUser
import de.connect2x.trixnity.client.user.UserService
import de.connect2x.trixnity.clientserverapi.client.MatrixClientServerApiClient
import de.connect2x.trixnity.clientserverapi.client.RoomApiClient
import de.connect2x.trixnity.clientserverapi.client.SyncState
import de.connect2x.trixnity.core.MSC4143
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent.StateEvent
import de.connect2x.trixnity.core.model.events.m.DirectEventContent
import de.connect2x.trixnity.core.model.events.m.MarkedUnreadEventContent
import de.connect2x.trixnity.core.model.events.m.room.CreateEventContent
import de.connect2x.trixnity.core.model.events.m.room.CreateEventContent.RoomType
import de.connect2x.trixnity.core.model.events.m.room.HistoryVisibilityEventContent
import de.connect2x.trixnity.core.model.events.m.room.JoinRulesEventContent
import de.connect2x.trixnity.core.model.events.m.room.MemberEventContent
import de.connect2x.trixnity.core.model.events.m.room.Membership
import de.connect2x.trixnity.core.model.events.m.room.PowerLevelsEventContent
import de.connect2x.trixnity.core.model.events.m.space.ChildEventContent
import de.connect2x.trixnity.core.model.events.m.space.ParentEventContent
import de.connect2x.trixnity.crypto.key.DeviceTrustLevel
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsBase
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.configureTestLogging
import de.connect2x.trixnity.messenger.createTestDefaultTrixnityMessengerModules
import de.connect2x.trixnity.messenger.eventually
import de.connect2x.trixnity.messenger.internal.utils.TestUriHandler
import de.connect2x.trixnity.messenger.isNot
import de.connect2x.trixnity.messenger.isRoomOf
import de.connect2x.trixnity.messenger.multi.ProfileManager
import de.connect2x.trixnity.messenger.resetMocks
import de.connect2x.trixnity.messenger.update
import de.connect2x.trixnity.messenger.util.UriHandler
import de.connect2x.trixnity.messenger.viewmodel.AccountInfo
import de.connect2x.trixnity.messenger.viewmodel.RootViewModelImpl
import de.connect2x.trixnity.messenger.viewmodel.ViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.ViewModelContextImpl
import de.connect2x.trixnity.messenger.viewmodel.spaces.RoomListSpace
import de.connect2x.trixnity.messenger.viewmodel.spaces.SpaceContentViewModelFactory
import de.connect2x.trixnity.messenger.viewmodel.spaces.SpaceRoomListViewModelFactory
import de.connect2x.trixnity.messenger.viewmodel.util.RoomName
import dev.mokkery.answering.BlockingAnsweringScope
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import io.kotest.matchers.Matcher as KoMatcher
import io.kotest.matchers.MatcherResult
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(MSC4143::class)
class RoomListViewModelTest {

    private val lifecycleRegistry: LifecycleRegistry = LifecycleRegistry()

    private val roomId1 = RoomId("!room1")
    private val roomId2 = RoomId("!room2")
    private val roomId3 = RoomId("!room3")
    private val roomId4 = RoomId("!room4")
    private val roomId5 = RoomId("!room5")
    private val spaceId1 = RoomId("!space1")
    private val spaceId2 = RoomId("!space2")

    private val user1 = UserId("user1", "server")
    private val user2 = UserId("user2", "server")
    private val user3 = UserId("user3", "server")

    private val user2Flow = MutableStateFlow(roomUser(roomId1, user2))

    val matrixClientMock = mock<MatrixClient>()

    val matrixClientMock2 = mock<MatrixClient>()

    val userServiceMock = mock<UserService>()

    val userServiceMock2 = mock<UserService>()

    val roomServiceMock = mock<RoomService>()

    val roomServiceMock2 = mock<RoomService>()

    val matrixClientServerApiClientMock = mock<MatrixClientServerApiClient>()

    val roomsApiClientMock = mock<RoomApiClient>()

    val roomNameMock = mock<RoomName>()

    val profileManagerMock = mock<ProfileManager>()

    val keyServiceMock = mock<KeyService>()

    val keyServiceMock2 = mock<KeyService>()

    val rtcServiceMock = mock<RtcService>()

    val rtcServiceMock2 = mock<RtcService>()

    val notificationService = mock<NotificationService>()

    private val onRoomSelectedMock = mock<Function2<UserId, RoomId, Unit>>()
    private val onAccountSelected = mock<Function0<Unit>>()

    var syncStateMocker: BlockingAnsweringScope<StateFlow<SyncState>>
    var roomName3Mocker: BlockingAnsweringScope<Flow<String>>

    private val roomCreateEventContent = CreateEventContent(type = RoomType.Room)
    private val spaceCreateEventContent = CreateEventContent(type = RoomType.Space)

    init {
        lifecycleRegistry.resume()

        resetMocks(
            matrixClientMock,
            matrixClientMock2,
            userServiceMock,
            userServiceMock2,
            roomServiceMock,
            roomServiceMock2,
            matrixClientServerApiClientMock,
            roomsApiClientMock,
            roomNameMock,
            profileManagerMock,
            keyServiceMock,
            keyServiceMock2,
            rtcServiceMock,
            rtcServiceMock2,
            onRoomSelectedMock,
            onAccountSelected,
            notificationService,
        )

        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { keyServiceMock }
                            single { rtcServiceMock }
                            single { notificationService }
                        }
                    )
                }
                .koin
        syncStateMocker = every { matrixClientMock.syncState }
        syncStateMocker returns MutableStateFlow(SyncState.RUNNING)
        every { matrixClientMock.userId } returns user1
        every { matrixClientMock.api } returns matrixClientServerApiClientMock
        every { matrixClientServerApiClientMock.room } returns roomsApiClientMock

        every { matrixClientMock2.userId } returns user2

        every { userServiceMock.getById(roomId1, user1) } returns MutableStateFlow(roomUser(roomId1, user1))
        every { userServiceMock.getById(roomId2, user1) } returns MutableStateFlow(roomUser(roomId2, user1))
        every { userServiceMock.getById(roomId1, user2) } returns user2Flow
        every { userServiceMock.getById(any(), user2) } returns MutableStateFlow(roomUser(roomId2, user2))
        every { userServiceMock.getById(roomId1, user3) } returns MutableStateFlow(roomUser(roomId1, user3))

        every { userServiceMock.getAll(roomId1) } returns
            MutableStateFlow(
                mapOf(user1 to flowOf(roomUser(roomId1, user1)), user2 to flowOf(roomUser(roomId1, user2)))
            )
        every { userServiceMock.getAll(roomId2) } returns
            MutableStateFlow(
                mapOf(user1 to flowOf(roomUser(roomId2, user1)), user2 to flowOf(roomUser(roomId2, user2)))
            )
        every { userServiceMock.getAll(roomId3) } returns
            MutableStateFlow(
                mapOf(user1 to flowOf(roomUser(roomId3, user1)), user3 to flowOf(roomUser(roomId3, user3)))
            )
        every { userServiceMock.getAll(roomId4) } returns
            MutableStateFlow(mapOf(user1 to flowOf(roomUser(roomId4, user1))))
        every { userServiceMock.getAll(roomId5) } returns MutableStateFlow(emptyMap())

        every { userServiceMock.getPresence(any()) } returns flowOf(null)

        every {
            roomServiceMock.getState(isNot(listOf(roomId5, spaceId1, spaceId2)), CreateEventContent::class, any())
        } returns
            flowOf(
                StateEvent(
                    content = roomCreateEventContent,
                    id = EventId(""),
                    sender = user1,
                    roomId = roomId1,
                    originTimestamp = 0L,
                    stateKey = "",
                )
            )
        every { roomServiceMock.getState(any(), JoinRulesEventContent::class, any()) } returns
            MutableStateFlow(
                StateEvent(
                    content = JoinRulesEventContent(joinRule = JoinRulesEventContent.JoinRule.Private),
                    EventId("1"),
                    user1,
                    roomId1,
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
                    EventId("1"),
                    user1,
                    roomId1,
                    0L,
                    stateKey = "",
                )
            )
        every { roomServiceMock.usersTyping } returns MutableStateFlow(mapOf())
        every { roomServiceMock.getAccountData(any(), MarkedUnreadEventContent::class, any()) } returns flowOf(null)
        every { roomServiceMock2.getAccountData(any(), MarkedUnreadEventContent::class, any()) } returns flowOf(null)

        every { roomServiceMock.getDraftMessage(any()) } returns flowOf(null)
        every { roomServiceMock2.getDraftMessage(any()) } returns flowOf(null)

        every { roomServiceMock.getOutbox(any()) } returns flowOf(emptyList())
        every { roomServiceMock2.getOutbox(any()) } returns flowOf(emptyList())

        every { rtcServiceMock.getMembers(any()) } returns flowOf(emptyMap())
        every { rtcServiceMock2.getMembers(any()) } returns flowOf(emptyMap())

        every { onRoomSelectedMock.invoke(any(), any()) } returns Unit

        every { onAccountSelected.invoke() } returns Unit

        every { roomNameMock.getRoomName(isRoomOf(roomId1), any(), any()) } returns flowOf("room1")
        every { roomNameMock.getRoomName(roomId1, any(), any()) } returns flowOf("room1")
        every { roomNameMock.getRoomName(isRoomOf(roomId2), matrixClientMock, any()) } returns flowOf("room2")
        every { roomNameMock.getRoomName(roomId2, matrixClientMock, any()) } returns flowOf("room2")
        roomName3Mocker = every { roomNameMock.getRoomName(isRoomOf(roomId3), matrixClientMock, any()) }
        roomName3Mocker returns flowOf("room3-but-also-room2")
        every { roomNameMock.getRoomName(roomId3, matrixClientMock, any()) } returns flowOf("room3-but-also-room2")
        every { roomNameMock.getRoomName(isRoomOf(roomId4), matrixClientMock, any()) } returns flowOf("room4")
        every { roomNameMock.getRoomName(roomId4, matrixClientMock, any()) } returns flowOf("room4")
        every { roomNameMock.getRoomName(isRoomOf(roomId5), matrixClientMock, any()) } returns flowOf("room5")
        every { roomNameMock.getRoomName(roomId5, matrixClientMock, any()) } returns flowOf("room5")
        every { roomNameMock.getRoomName(isRoomOf(spaceId1), matrixClientMock, any()) } returns
            flowOf("space and beyond")
        every { roomNameMock.getRoomName(isRoomOf(spaceId2), matrixClientMock, any()) } returns
            flowOf("space and beyond and beyonder")

        every { roomServiceMock.getAllState(spaceId1, ChildEventContent::class) } returns flowOf(mapOf())

        every { userServiceMock.getAccountData(DirectEventContent::class) } returns
            MutableStateFlow(DirectEventContent(mappings = mapOf(user2 to setOf(roomId1))))

        every { profileManagerMock.profiles } returns MutableStateFlow(emptyMap())
        every { profileManagerMock.closeProfile() } returns Unit
        every { notificationService.getCount(any()) } returns flowOf(0)
        every { notificationService.isUnread(any()) } returns flowOf(false)
    }

    @BeforeTest
    fun setup() {
        configureTestLogging()
    }

    @Test
    fun `space membership is watched while its list is hidden`() = runTest {
        for (membership in listOf(Membership.LEAVE, Membership.BAN, null)) {
            val space = MutableStateFlow<Room?>(Room(spaceId1, createEventContent = spaceCreateEventContent))
            every { roomServiceMock.getById(spaceId1) } returns space
            var backCalls = 0
            roomListViewModel(space = RoomListSpace(user1, spaceId1), onSpaceBack = { backCalls++ })
            delay(1)
            backCalls shouldBe 0
            space.value = membership?.let { space.value!!.copy(membership = it) }
            eventually(2.seconds) { backCalls shouldBe 1 }
            space.value = null
            delay(1)
            backCalls shouldBe 1
        }
    }

    @Test
    fun `space account switching keeps only joined memberships in the current space`() = runTest {
        every { matrixClientMock2.di } returns koinApplication { modules(module { single { roomServiceMock2 } }) }.koin
        for (membership in listOf(Membership.JOIN, Membership.INVITE, Membership.LEAVE, Membership.BAN, null)) {
            every { roomServiceMock2.getById(spaceId1) } returns
                flowOf(
                    membership?.let { Room(spaceId1, membership = it, createEventContent = spaceCreateEventContent) }
                )
            val selected = mutableListOf<UserId?>()
            val cut =
                roomListViewModel(
                    matrixClients = mapOf(user1 to matrixClientMock, user2 to matrixClientMock2),
                    space = RoomListSpace(user1, spaceId1),
                    onSpaceAccountSelected = { selected += it },
                )
            cut.accountViewModel.selectActiveAccount(user2)
            eventually(2.seconds) { selected shouldBe listOf(if (membership == Membership.JOIN) user2 else null) }
        }
    }

    @Test
    fun `a delayed space membership check cannot override a newer account selection`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        every { matrixClientMock2.di } returns koinApplication { modules(module { single { roomServiceMock2 } }) }.koin
        every { roomServiceMock2.getById(spaceId1) } returns
            flow {
                started.complete(Unit)
                release.await()
                emit(Room(spaceId1, createEventContent = spaceCreateEventContent))
            }
        val thirdClient = mock<MatrixClient>()
        val thirdRooms = mock<RoomService>()
        every { thirdClient.di } returns koinApplication { modules(module { single { thirdRooms } }) }.koin
        every { thirdRooms.getById(spaceId1) } returns
            flowOf(Room(spaceId1, createEventContent = spaceCreateEventContent))
        val selected = mutableListOf<UserId?>()
        val cut =
            roomListViewModel(
                matrixClients = mapOf(user1 to matrixClientMock, user2 to matrixClientMock2, user3 to thirdClient),
                space = RoomListSpace(user1, spaceId1),
                onSpaceAccountSelected = { selected += it },
            )
        cut.accountViewModel.selectActiveAccount(user2)
        started.await()
        cut.accountViewModel.selectActiveAccount(user3)
        eventually(2.seconds) { selected shouldBe listOf(user3) }
        release.complete(Unit)
        eventually(2.seconds) { selected shouldBe listOf(user3) }
    }

    @Test
    fun `space list reuses room elements and sorting while tracking child membership`() = runTest {
        val parent = MutableStateFlow(Room(spaceId1, createEventContent = spaceCreateEventContent))
        val older =
            MutableStateFlow(
                Room(
                    roomId1,
                    createEventContent = roomCreateEventContent,
                    lastRelevantEventTimestamp = Instant.fromEpochMilliseconds(1),
                )
            )
        val newer =
            MutableStateFlow(
                Room(
                    roomId2,
                    createEventContent = roomCreateEventContent,
                    lastRelevantEventTimestamp = Instant.fromEpochMilliseconds(2),
                )
            )
        val unjoined =
            MutableStateFlow(Room(roomId3, membership = Membership.LEAVE, createEventContent = roomCreateEventContent))
        val unrelated = Room(roomId4, createEventContent = roomCreateEventContent)
        val child =
            MutableStateFlow(
                spaceChildEvent(spaceId1, roomId1).copy(content = ChildEventContent(via = setOf("server")))
            )
        every { roomServiceMock.getAllState(any(), ParentEventContent::class) } returns flowOf(emptyMap())
        every { roomServiceMock2.getAllState(any(), ParentEventContent::class) } returns flowOf(emptyMap())
        every { roomServiceMock.getAll() } returns
            flowOf(
                mapOf(
                    spaceId1 to parent,
                    roomId1 to older,
                    roomId2 to newer,
                    roomId3 to unjoined,
                    roomId4 to flowOf(unrelated),
                )
            )
        every { roomServiceMock.getById(spaceId1) } returns parent
        every { roomServiceMock.getById(roomId1) } returns older
        every { roomServiceMock.getById(roomId2) } returns newer
        every { roomServiceMock.getById(roomId4) } returns flowOf(unrelated)
        every { roomServiceMock.getAllState(spaceId1, ChildEventContent::class) } returns
            flowOf(
                mapOf(
                    roomId1.full to child,
                    roomId2.full to
                        flowOf(
                            spaceChildEvent(spaceId1, roomId2).copy(content = ChildEventContent(via = setOf("server")))
                        ),
                    roomId3.full to
                        flowOf(
                            spaceChildEvent(spaceId1, roomId3).copy(content = ChildEventContent(via = setOf("server")))
                        ),
                )
            )
        val parentLink = MutableStateFlow<StateEvent<ParentEventContent>?>(null)
        every { roomServiceMock.getAllState(roomId4, ParentEventContent::class) } returns
            flowOf(mapOf(spaceId1.full to parentLink))
        every { roomServiceMock.getState(spaceId1, CreateEventContent::class, "") } returns
            flowOf(
                StateEvent(
                    CreateEventContent(type = RoomType.Space),
                    EventId("$" + "create"),
                    user1,
                    spaceId1,
                    1L,
                    stateKey = "",
                )
            )
        val parentPower =
            MutableStateFlow(
                StateEvent(
                    PowerLevelsEventContent(users = mapOf(user2 to 50)),
                    EventId("$" + "power"),
                    user1,
                    spaceId1,
                    2L,
                    stateKey = "",
                )
            )
        every { roomServiceMock.getState(spaceId1, PowerLevelsEventContent::class, "") } returns parentPower
        every { roomServiceMock.getState(spaceId1, ChildEventContent::class, roomId4.full) } returns flowOf(null)
        every { roomServiceMock.getState(spaceId1, MemberEventContent::class, user2.full) } returns
            flowOf(
                StateEvent(
                    MemberEventContent(membership = Membership.JOIN),
                    EventId("$" + "member"),
                    user2,
                    spaceId1,
                    3L,
                    stateKey = user2.full,
                )
            )
        val cut = roomListViewModel(space = RoomListSpace(user1, spaceId1))
        subscribe(cut)
        eventually(2.seconds) { cut.elements.value.map { it.roomId } shouldBe listOf(roomId2, roomId1) }
        cut.elements.value.map { it.account }.toSet() shouldBe setOf(user1)
        cut.showSearch.value = true
        cut.searchTerm.update("room2")
        eventually(2.seconds) { cut.elements.value.map { it.roomId } shouldBe listOf(roomId2) }
        cut.searchTerm.update("room4")
        eventually(2.seconds) { cut.elements.value shouldBe emptyList() }
        cut.searchTerm.update("")
        eventually(2.seconds) { cut.elements.value.map { it.roomId } shouldBe listOf(roomId2, roomId1) }
        child.value = child.value.copy(content = ChildEventContent(via = emptySet()))
        eventually(2.seconds) { cut.elements.value.map { it.roomId } shouldBe listOf(roomId2) }
        newer.value = newer.value.copy(membership = Membership.LEAVE)
        eventually(2.seconds) { cut.elements.value shouldBe emptyList() }
        newer.value = newer.value.copy(membership = Membership.JOIN)
        eventually(2.seconds) { cut.elements.value.map { it.roomId } shouldBe listOf(roomId2) }
        parentLink.value =
            StateEvent(
                ParentEventContent(via = setOf("server")),
                EventId("$" + "parent"),
                user2,
                roomId4,
                4L,
                stateKey = spaceId1.full,
            )
        eventually(2.seconds) { cut.elements.value.map { it.roomId }.toSet() shouldBe setOf(roomId2, roomId4) }
        parentPower.value = parentPower.value.copy(content = PowerLevelsEventContent(users = mapOf(user2 to 49)))
        eventually(2.seconds) { cut.elements.value.map { it.roomId } shouldBe listOf(roomId2) }
        parent.value = parent.value.copy(membership = Membership.LEAVE)
        eventually(2.seconds) { cut.elements.value shouldBe emptyList() }
    }

    @Test
    fun `sort rooms by last received message`() = runTest {
        every { roomServiceMock.getState(roomId5, CreateEventContent::class, "") } returns
            flowOf(
                StateEvent(
                    CreateEventContent(),
                    EventId("\$event-a"),
                    user2,
                    roomId5,
                    Instant.parse("2021-11-04T17:00:00Z").toEpochMilliseconds(),
                    stateKey = "",
                )
            )
        val eventId1 = EventId("1")
        val room1 =
            Room(
                roomId1,
                createEventContent = roomCreateEventContent,
                lastRelevantEventId = eventId1,
                lastRelevantEventTimestamp = Instant.parse("2021-11-03T14:00:00Z"),
            )
        val eventId2 = EventId("2")
        val room2 =
            Room(
                roomId2,
                createEventContent = roomCreateEventContent,
                lastRelevantEventId = eventId2,
                lastRelevantEventTimestamp = Instant.parse("2021-11-04T19:00:00Z"),
            )
        val eventId3 = EventId("3")
        val room3 =
            Room(
                roomId3,
                createEventContent = roomCreateEventContent,
                lastRelevantEventId = eventId3,
                lastRelevantEventTimestamp = Instant.parse("2021-11-04T18:00:00Z"),
            )
        val room4 = Room(roomId4, createEventContent = roomCreateEventContent)
        val room5 =
            Room(roomId5, createEventContent = roomCreateEventContent, lastRelevantEventTimestamp = null) // with invite
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                    roomId4 to MutableStateFlow(room4),
                    roomId5 to MutableStateFlow(room5),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)
        every { roomServiceMock.getById(roomId4) } returns MutableStateFlow(room4)
        every { roomServiceMock.getById(roomId5) } returns MutableStateFlow(room5)

        val cut = roomListViewModel()
        subscribe(cut)

        val list = cut.elements.onEach { println(it) }.first { it.size == 5 }
        list[0].roomId shouldBe roomId2
        list[1].roomId shouldBe roomId3
        list[2].roomId shouldBe roomId5
        list[3].roomId shouldBe roomId1
        list[4].roomId shouldBe roomId4
    }

    @Test
    fun `set 'initialSyncFinished' to 'true' when the initial sync with the matrix server is completed`() = runTest {
        every { roomServiceMock.getAll() } returns MutableStateFlow(emptyMap())
        val syncState = MutableStateFlow(SyncState.STARTED)
        syncStateMocker returns syncState

        val cut = roomListViewModel()
        subscribe(cut)

        syncState.value = SyncState.INITIAL_SYNC
        delay(100)
        cut.initialSyncFinished.value shouldBe false

        syncState.value = SyncState.RUNNING
        delay(100)
        cut.initialSyncFinished.value shouldBe true
    }

    @Test
    fun `leave 'initialSyncFinished as 'false' when the client reconnects to the matrix server`() = runTest {
        every { roomServiceMock.getAll() } returns MutableStateFlow(emptyMap())
        val syncState = MutableStateFlow(SyncState.RUNNING)
        syncStateMocker returns syncState

        val cut = roomListViewModel()
        subscribe(cut)

        delay(10)
        cut.initialSyncFinished.value shouldBe true

        syncState.value = SyncState.TIMEOUT
        delay(10)
        cut.initialSyncFinished.value shouldBe false

        syncState.value = SyncState.RUNNING
        delay(10)
        cut.initialSyncFinished.value shouldBe false
    }

    @Test
    fun `open room from encoded notification callback`() = runTest {
        val roomId = RoomId("!room/#?%:example.org")
        val room = Room(roomId, createEventContent = roomCreateEventContent)
        every { roomServiceMock.getById(roomId) } returns flowOf(room)
        every { roomServiceMock.getAll() } returns flowOf(mapOf(roomId to flowOf(room)))
        for (appUri in listOf("test:", "test://app", "https://example.org:443", "HTTPS://example.org")) {
            val uriHandler = TestUriHandler()
            val cut = roomListViewModel(uriHandler = uriHandler, appUri = appUri)
            subscribe(cut)
            delay(10)

            uriHandler.emit("$appUri/matrix:roomid/room%2F%23%3F%25:example.org?via=example.org")
            delay(10)

            verify { onRoomSelectedMock.invoke(any(), roomId) }
            resetMocks(onRoomSelectedMock)
            every { onRoomSelectedMock.invoke(any(), any()) } returns Unit
        }
    }

    @Test
    fun `open a normal room on selection`() = runTest {
        val room = Room(roomId1, createEventContent = roomCreateEventContent)
        every { roomServiceMock.getById(roomId1) } returns flowOf(room)
        every { roomServiceMock.getAll() } returns MutableStateFlow(mapOf(roomId1 to MutableStateFlow(Room(roomId1))))
        var joinedRoomWasCalled = false
        everySuspend { roomsApiClientMock.joinRoom(roomId1, any(), any(), any()) } calls
            {
                joinedRoomWasCalled = true
                Result.success(roomId1)
            }

        val cut = roomListViewModel()
        subscribe(cut)

        cut.selectRoom(roomId1)
        delay(10)

        joinedRoomWasCalled shouldBe false
        verify { onRoomSelectedMock.invoke(any(), roomId1) }
    }

    @Test
    fun `open a room with membership leave on selection`() = runTest {
        val room = Room(roomId1, createEventContent = roomCreateEventContent, membership = Membership.LEAVE)
        every { roomServiceMock.getById(roomId1) } returns flowOf(room)
        every { roomServiceMock.getAll() } returns MutableStateFlow(mapOf(roomId1 to MutableStateFlow(Room(roomId1))))

        val cut = roomListViewModel()
        subscribe(cut)

        cut.selectRoom(roomId1)
        delay(10)

        verify { onRoomSelectedMock.invoke(any(), roomId1) }
    }

    @Test
    fun `do nothing when selecting invited room`() = runTest {
        val room = Room(roomId1, membership = Membership.INVITE)
        every { roomServiceMock.getById(roomId1) } returns flowOf(room)
        every { roomServiceMock.getAll() } returns MutableStateFlow(mapOf(roomId1 to MutableStateFlow(Room(roomId1))))
        val syncState = MutableStateFlow(SyncState.ERROR)
        syncStateMocker returns syncState

        val cut = roomListViewModel()
        subscribe(cut)

        cut.selectRoom(roomId1)
        delay(10)

        cut.error.value shouldBe null
        cut.selectedRoomId.value shouldBe RoomId("!roomId") // default when initialized in test case
    }

    @Test
    fun `not show search initially`() = runTest {
        every { roomServiceMock.getAll() } returns MutableStateFlow(mapOf())
        val cut = roomListViewModel()
        subscribe(cut)

        cut.showSearch.value shouldBe false
    }

    @Test
    fun `yield all rooms as search result when search term which is blank`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(mapOf(roomId1 to MutableStateFlow(room1), roomId2 to MutableStateFlow(room2)))
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("")
        delay(10)
        cut.elements.value shouldHaveSize 2

        cut.searchTerm.update("  ")
        delay(10)
        cut.elements.value shouldHaveSize 2
    }

    @Test
    fun `contain search term in all search results`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)

        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("2")
        delay(301) // 300 ms debounce

        cut.elements.value shouldHaveSize 2
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId2, roomId3)))
    }

    @Test
    fun `change search results when the search term changes`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)

        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("2")
        delay(301) // 300 ms debounce
        cut.searchTerm.update("1")
        delay(301) // 300 ms debounce

        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId1)))
    }

    @Test
    fun `show a newly added room that fits the ongoing search term`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        val roomList = MutableStateFlow(mapOf(roomId1 to MutableStateFlow(room1), roomId2 to MutableStateFlow(room2)))
        every { roomServiceMock.getAll() } returns roomList
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)

        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("2")
        delay(301) // 300 ms debounce
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId2)))

        roomList.value =
            mapOf(
                roomId1 to MutableStateFlow(room1),
                roomId2 to MutableStateFlow(room2),
                roomId3 to MutableStateFlow(room3),
            )
        delay(10) // no debounce, since search term stays the same
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId2, roomId3)))
    }

    @Test
    fun `remove room from search result when it is removed`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        val roomList =
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                )
            )
        every { roomServiceMock.getAll() } returns roomList
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)

        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("2")
        delay(301) // 300 ms debounce
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId2, roomId3)))

        roomList.value = mapOf(roomId1 to MutableStateFlow(room1), roomId2 to MutableStateFlow(room2))
        delay(10000) // no debounce, since search term stays the same
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId2)))
    }

    @Test
    fun `remove a room from the search result when its name changes and it no longer fits the search term`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        val room3NameFlow = MutableStateFlow("room2-other")
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)
        roomName3Mocker returns room3NameFlow

        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("2")
        delay(301) // 300 ms debounce

        room3NameFlow.value = "completely different"
        delay(1000) // no debounce, since search term stays the same
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId2)))
    }

    @Test
    fun `add a newly added room to the search result when it fits the search term`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        val room3NameFlow = MutableStateFlow("room2-other")
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)
        every { roomNameMock.getRoomName(room3, matrixClientMock, any()) } returns room3NameFlow
        roomName3Mocker returns room3NameFlow

        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("1")
        delay(301) // 300 ms debounce
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId1)))

        room3NameFlow.value = "I am number 1"
        delay(10.seconds) // no debounce, since search term stays the same
        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId1, roomId3)))
    }

    @Test
    fun `show rooms without whitespace when adding a whitespace to the end of search term`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)

        val cut = roomListViewModel()
        subscribe(cut)

        cut.searchTerm.update("2")
        delay(301) // 300 ms debounce
        cut.searchTerm.update("2 ")
        delay(301) // 300 ms debounce

        cut.elements.value.should(containRoomListElementViewModelsFor(listOf(roomId2)))
    }

    @Test
    fun `not show spaces in room list`() = runTest {
        val room1 = Room(roomId1, createEventContent = roomCreateEventContent)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val space = Room(spaceId1, createEventContent = spaceCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    spaceId1 to MutableStateFlow(space),
                    roomId3 to MutableStateFlow(room3),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(spaceId1) } returns MutableStateFlow(space)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)

        val cut = roomListViewModel()
        subscribe(cut)
        delay(10)

        cut.elements.value shouldHaveSize 3
    }

    @Test
    fun `only show rooms and direct chats of selected account`() = runTest {
        val roomId21 = RoomId("!room21") // direct room
        val roomId22 = RoomId("!room22") // group
        val roomId23 = RoomId("!room23") // group
        val spaceId21 = RoomId("!space21") // space with room23
        every { matrixClientMock2.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock2 }
                            single { userServiceMock2 }
                            single { rtcServiceMock2 }
                            single { notificationService }
                        }
                    )
                }
                .koin
        every { matrixClientMock2.userId } returns user2
        every { matrixClientMock2.api } returns matrixClientServerApiClientMock
        every { matrixClientMock2.syncState } returns MutableStateFlow(SyncState.RUNNING)

        every { userServiceMock2.getById(roomId21, user1) } returns MutableStateFlow(roomUser(roomId21, user1))
        every { userServiceMock2.getById(roomId22, user1) } returns MutableStateFlow(roomUser(roomId22, user1))
        every { userServiceMock2.getById(roomId21, user2) } returns user2Flow
        every { userServiceMock2.getById(any(), user2) } returns MutableStateFlow(roomUser(roomId22, user2))
        every { userServiceMock2.getById(roomId21, user3) } returns MutableStateFlow(roomUser(roomId21, user3))

        every { userServiceMock2.getAll(roomId21) } returns
            MutableStateFlow(
                mapOf(user1 to flowOf(roomUser(roomId21, user1)), user2 to flowOf(roomUser(roomId21, user2)))
            )
        every { userServiceMock2.getAll(roomId22) } returns
            MutableStateFlow(
                mapOf(user1 to flowOf(roomUser(roomId22, user1)), user2 to flowOf(roomUser(roomId22, user2)))
            )
        every { userServiceMock2.getAll(roomId23) } returns
            MutableStateFlow(
                mapOf(user1 to flowOf(roomUser(roomId23, user1)), user3 to flowOf(roomUser(roomId23, user3)))
            )
        every { userServiceMock2.getPresence(any()) } returns flowOf(null)

        every {
            roomServiceMock2.getState(isNot(listOf(spaceId2, spaceId21)), CreateEventContent::class, any())
        } returns
            flowOf(
                StateEvent(
                    content = CreateEventContent(),
                    id = EventId(""),
                    sender = user1,
                    roomId = roomId1,
                    originTimestamp = 0L,
                    stateKey = "",
                )
            )
        every { roomServiceMock2.getState(any(), JoinRulesEventContent::class, any()) } returns
            flowOf(
                StateEvent(
                    content = JoinRulesEventContent(JoinRulesEventContent.JoinRule.Invite),
                    id = EventId(""),
                    sender = user1,
                    roomId = roomId1,
                    originTimestamp = 0L,
                    stateKey = "",
                )
            )
        every { roomServiceMock2.getState(any(), HistoryVisibilityEventContent::class, any()) } returns
            MutableStateFlow(
                StateEvent(
                    content =
                        HistoryVisibilityEventContent(
                            historyVisibility = HistoryVisibilityEventContent.HistoryVisibility.JOINED
                        ),
                    EventId("1"),
                    user1,
                    roomId1,
                    0L,
                    stateKey = "",
                )
            )

        every { roomNameMock.getRoomName(any<Room>(), any(), any()) } returns flowOf("room")
        every { roomNameMock.getRoomName(any<RoomId>(), any(), any()) } returns flowOf("room")

        every { userServiceMock2.getAccountData(DirectEventContent::class) } returns
            MutableStateFlow(DirectEventContent(mappings = mapOf(user2 to setOf(roomId21))))

        val room1 = Room(roomId1, createEventContent = roomCreateEventContent, isDirect = true)
        val room2 = Room(roomId2, createEventContent = roomCreateEventContent)
        val room3 = Room(roomId3, createEventContent = roomCreateEventContent)
        val room4 = Room(roomId4, createEventContent = roomCreateEventContent)
        val room21 = Room(roomId21, createEventContent = roomCreateEventContent, isDirect = true)
        val room22 = Room(roomId22, createEventContent = roomCreateEventContent)
        val room23 = Room(roomId23, createEventContent = roomCreateEventContent)
        val space2 = Room(spaceId2, createEventContent = spaceCreateEventContent)
        val space21 = Room(spaceId21, createEventContent = spaceCreateEventContent)
        every { roomServiceMock.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId1 to MutableStateFlow(room1),
                    roomId2 to MutableStateFlow(room2),
                    roomId3 to MutableStateFlow(room3),
                    roomId4 to MutableStateFlow(room4),
                    spaceId2 to MutableStateFlow(space2),
                )
            )
        every { roomServiceMock2.getAll() } returns
            MutableStateFlow(
                mapOf(
                    roomId21 to MutableStateFlow(room21),
                    roomId22 to MutableStateFlow(room22),
                    roomId23 to MutableStateFlow(room23),
                    spaceId21 to MutableStateFlow(space21),
                )
            )
        every { roomServiceMock.getById(roomId1) } returns MutableStateFlow(room1)
        every { roomServiceMock.getById(roomId2) } returns MutableStateFlow(room2)
        every { roomServiceMock.getById(roomId3) } returns MutableStateFlow(room3)
        every { roomServiceMock.getById(roomId4) } returns MutableStateFlow(room4)
        every { roomServiceMock.getById(spaceId2) } returns MutableStateFlow(space2)
        every { roomServiceMock2.getById(roomId21) } returns MutableStateFlow(room21)
        every { roomServiceMock2.getById(roomId22) } returns MutableStateFlow(room22)
        every { roomServiceMock2.getById(roomId23) } returns MutableStateFlow(room23)
        every { roomServiceMock2.getById(spaceId21) } returns MutableStateFlow(space21)

        every { roomServiceMock.getState(spaceId2, CreateEventContent::class, "") } returns
            flowOf(
                StateEvent(
                    CreateEventContent(federate = false, roomVersion = "", type = RoomType.Space),
                    EventId(""),
                    UserId(""),
                    RoomId(""),
                    0L,
                    stateKey = "",
                )
            )
        every { roomServiceMock2.getState(spaceId21, CreateEventContent::class, "") } returns
            flowOf(
                StateEvent(
                    CreateEventContent(federate = false, roomVersion = "", type = RoomType.Space),
                    EventId(""),
                    UserId(""),
                    RoomId(""),
                    0L,
                    stateKey = "",
                )
            )

        every { roomServiceMock.getAllState(spaceId2, ChildEventContent::class) } returns
            flowOf(
                mapOf(
                    roomId2.full to flowOf(spaceChildEvent(spaceId2, roomId2)),
                    roomId3.full to flowOf(spaceChildEvent(spaceId2, roomId3)),
                )
            )
        every { roomServiceMock2.getAllState(spaceId2, ChildEventContent::class) } returns flowOf(mapOf())
        every { roomServiceMock2.getAllState(spaceId21, ChildEventContent::class) } returns
            flowOf(mapOf(roomId23.full to flowOf(spaceChildEvent(spaceId21, roomId23))))

        every { userServiceMock.getAll(spaceId2) } returns
            MutableStateFlow(
                mapOf(
                    user1 to flowOf(roomUser(spaceId2, user1)),
                    user2 to flowOf(roomUser(spaceId2, user2)),
                    user3 to flowOf(roomUser(spaceId2, user3)),
                )
            )
        every { userServiceMock2.getAll(spaceId2) } returns MutableStateFlow(mapOf())
        every { userServiceMock2.getAll(spaceId21) } returns MutableStateFlow(mapOf())

        every { roomServiceMock2.usersTyping } returns MutableStateFlow(mapOf())

        val cut = roomListViewModel(mapOf(user1 to matrixClientMock, user2 to matrixClientMock2))
        subscribe(cut)

        // all rooms, spaces, etc. are visible
        cut.elements.first {
            println("(1) ... ${it.map { it.roomId }}")
            it.size == 7
        }

        cut.accountViewModel.selectActiveAccount(user2)
        // only rooms, spaces, etc. of account 'test2' are visible
        cut.elements.first {
            println("(2) ... ${it.map { it.roomId }}")
            it.size == 3
        }
    }

    @Test
    fun `trigger account verification`() = runTest {
        val verificationTriggers = MutableStateFlow<List<UserId>>(listOf())
        val cut = roomListViewModel(onVerificationStarted = { userId -> verificationTriggers.value += userId })
        subscribe(cut)

        verificationTriggers.first().size shouldBe 0

        cut.verifyAccount(UserId("Timmy"))

        eventually(1.seconds) {
            verificationTriggers.first().size shouldBe 1
            verificationTriggers.first()[0].localpart shouldBe "Timmy"
        }
    }

    @Test
    fun `get unverified accounts`() = runTest {
        val cut = roomListViewModel(mapOf(user1 to matrixClientMock, user2 to matrixClientMock2))
        subscribe(cut)
        val syncState = MutableStateFlow(SyncState.STOPPED)

        every { matrixClientMock2.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock2 }
                            single { userServiceMock2 }
                            single { keyServiceMock2 }
                            single { rtcServiceMock2 }
                            single { notificationService }
                        }
                    )
                }
                .koin

        every { keyServiceMock.getTrustLevel(any<UserId>(), any()) } returns flowOf(DeviceTrustLevel.CrossSigned(true))
        every { keyServiceMock2.getTrustLevel(any<UserId>(), any()) } returns
            flowOf(DeviceTrustLevel.CrossSigned(false))
        every { matrixClientMock.userId } returns user1
        every { matrixClientMock2.userId } returns user2
        every { matrixClientMock.deviceId } returns "device1"
        every { matrixClientMock2.deviceId } returns "device2"
        every { matrixClientMock.syncState } returns syncState
        every { matrixClientMock2.syncState } returns syncState
        every { roomServiceMock.getAll() } returns MutableStateFlow(mapOf())
        every { roomServiceMock2.getAll() } returns MutableStateFlow(mapOf())
        every { userServiceMock2.getAccountData(DirectEventContent::class) } returns
            MutableStateFlow(DirectEventContent(mappings = mapOf()))

        backgroundScope.launch { cut.unverifiedAccounts.collect() }
        delay(10)
        cut.unverifiedAccounts.first() shouldBe listOf(user2)
    }

    @Test
    fun `update search results empty information when no rooms exist`() = runTest {
        val cut = roomListViewModel(matrixClients = mapOf(user1 to matrixClientMock))
        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { keyServiceMock }
                            single { rtcServiceMock }
                            single { notificationService }
                        }
                    )
                }
                .koin
        every { roomServiceMock.getAll() } returns flowOf(mapOf())
        subscribe(cut)
        delay(10)
        cut.elements.value.size shouldBe 0
        cut.searchResultsEmpty.value shouldBe false

        cut.showSearch.value = true
        cut.searchTerm.update("KeinErgebnis")
        delay(600)
        cut.searchResultsEmpty.value shouldBe false
    }

    @Test
    fun `update search results empty information when rooms were found`() = runTest {
        val cut = roomListViewModel(matrixClients = mapOf(user1 to matrixClientMock))
        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { keyServiceMock }
                            single { rtcServiceMock }
                            single { notificationService }
                        }
                    )
                }
                .koin
        every { roomServiceMock.getAll() } returns flowOf(mapOf(roomId1 to flowOf(Room(roomId1))))
        every { roomServiceMock.getById(roomId1) } returns flowOf()
        subscribe(cut)
        delay(10)
        cut.elements.value.size shouldBe 1
        cut.searchResultsEmpty.value shouldBe false

        cut.showSearch.value = true
        cut.searchTerm.update("room1")
        delay(600)
        cut.searchResultsEmpty.value shouldBe false
    }

    @Test
    fun `update search results empty information when rooms exist but none fulfill the search criteria`() = runTest {
        val cut = roomListViewModel(matrixClients = mapOf(user1 to matrixClientMock))
        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { keyServiceMock }
                            single { rtcServiceMock }
                            single { notificationService }
                        }
                    )
                }
                .koin
        every { roomServiceMock.getAll() } returns flowOf(mapOf(roomId1 to flowOf(Room(roomId1))))
        every { roomServiceMock.getById(roomId1) } returns flowOf(Room(roomId1))
        subscribe(cut)
        delay(10)
        cut.elements.value.size shouldBe 1
        cut.searchResultsEmpty.value shouldBe false

        cut.showSearch.value = true
        cut.searchTerm.update("KeinErgebnis")
        delay(600)
        cut.searchResultsEmpty.value shouldBe true
    }

    @Test
    fun `should update room element when selected account changes and both accounts are in the room`() = runTest {
        val cut = roomListViewModel(matrixClients = mapOf(user1 to matrixClientMock, user2 to matrixClientMock2))
        val syncState = MutableStateFlow(SyncState.STOPPED)
        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { keyServiceMock }
                            single { notificationService }
                            single { rtcServiceMock }
                        }
                    )
                }
                .koin
        every { matrixClientMock2.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { keyServiceMock2 }
                            single { rtcServiceMock2 }
                            single { notificationService }
                        }
                    )
                }
                .koin
        every { matrixClientMock2.syncState } returns syncState
        every { roomServiceMock.getAll() } returns flowOf(mapOf(roomId1 to flowOf(Room(roomId1))))
        every { roomServiceMock.getById(roomId1) } returns flowOf(Room(roomId1))
        cut.accountViewModel.selectActiveAccount(user1)
        subscribe(cut)

        delay(10.milliseconds)
        cut.elements.value.size shouldBe 1
        cut.elements.value.first().account shouldBe user1

        cut.accountViewModel.selectActiveAccount(user2)
        delay(10.milliseconds)
        cut.elements.value.size shouldBe 1
        cut.elements.value.first().account shouldBe user2
    }

    private fun TestScope.subscribe(cut: RoomListViewModel) = backgroundScope.launch {
        launch { cut.selectedRoomId.collect(::println) }
        launch { cut.error.collect(::println) }
        launch { cut.errorType.collect(::println) }
        launch { cut.elements.collect(::println) }
        launch { cut.initialSyncFinished.collect(::println) }
        launch { cut.showSearch.collect(::println) }
        launch { cut.searchTerm.collect(::println) }
        launch { cut.searchResultsEmpty.collect(::println) }
    }

    private fun TestScope.roomListViewModel(
        matrixClients: Map<UserId, MatrixClient> = mapOf(user1 to matrixClientMock),
        onVerificationStarted: ((UserId) -> Unit)? = null,
        uriHandler: UriHandler? = null,
        appUri: String? = null,
        space: RoomListSpace? = null,
        onSpaceAccountSelected: (UserId?) -> Unit = { onAccountSelected() },
        onSpaceBack: () -> Unit = {},
    ): RoomListViewModel {
        val koin =
            koinApplication {
                    modules(
                        createTestDefaultTrixnityMessengerModules(matrixClients) +
                            module {
                                single { roomNameMock }
                                if (uriHandler != null) single<UriHandler> { uriHandler }
                                if (appUri != null) single { MatrixMessengerConfiguration(appUri = appUri) }
                                single { profileManagerMock }
                                single<SpaceContentViewModelFactory> { SpaceContentViewModelFactory }
                                single<AccountViewModelFactory> {
                                    object : AccountViewModelFactory {
                                        override fun create(
                                            viewModelContext: ViewModelContext,
                                            onAccountSelected: (UserId?) -> Unit,
                                            onUserSettingsSelected: () -> Unit,
                                            onShowAppInfo: () -> Unit,
                                            onShowAccounts: () -> Unit,
                                        ): AccountViewModel {
                                            return object : AccountViewModel {
                                                override val activeAccount: StateFlow<UserId?> = MutableStateFlow(null)
                                                override val isSingleAccount: StateFlow<Boolean> =
                                                    MutableStateFlow(false)
                                                override val accounts: StateFlow<List<AccountInfo>> =
                                                    MutableStateFlow(listOf())
                                                override val globalNotificationCount: StateFlow<String?> =
                                                    MutableStateFlow(null)
                                                override val accountNotificationCounts:
                                                    StateFlow<Map<UserId, String?>> =
                                                    MutableStateFlow(emptyMap())

                                                override fun selectActiveAccount(userId: UserId?) {
                                                    backgroundScope.launch {
                                                        this@single.get<MatrixMessengerSettingsHolder>().update<
                                                            MatrixMessengerSettingsBase
                                                        > {
                                                            it.copy(selectedAccount = userId)
                                                        }
                                                        onAccountSelected(userId)
                                                    }
                                                }

                                                override fun openUserSettings() {}

                                                override fun openUserAccounts() {}

                                                override fun openAppInfo() {}
                                            }
                                        }
                                    }
                                }
                            }
                    )
                }
                .koin
        koin.createScope<RootViewModelImpl>()
        val context =
            ViewModelContextImpl(
                componentContext = DefaultComponentContext(lifecycleRegistry),
                di = koin,
                coroutineContext = backgroundScope.coroutineContext,
                name = "RoomList",
            )
        return if (space != null)
            SpaceRoomListViewModelFactory.create(
                    viewModelContext = context,
                    space = space,
                    onSelect = {},
                    onBack = onSpaceBack,
                    exploreSelected = MutableStateFlow(false),
                    onOpenExplore = {},
                    selectedRoomId = MutableStateFlow(RoomId("!roomId")),
                    onRoomSelected = onRoomSelectedMock,
                    onStartCreateNewRoom = mock(),
                    onShowAccounts = mock(),
                    onUserSettingsSelected = mock(),
                    onOpenAppInfo = mock(),
                    onSendLogs = mock(),
                    onAccountSelected = onSpaceAccountSelected,
                    onSpaceUnavailable = { onSpaceAccountSelected(null) },
                    onStartVerification = onVerificationStarted ?: mock(),
                    onCloseRoom = mock(),
                )
                .rooms
        else
            RoomListViewModelFactory.create(
                viewModelContext = context,
                selectedRoomId = MutableStateFlow(RoomId("!roomId")),
                onRoomSelected = onRoomSelectedMock,
                onStartCreateNewRoom = mock(),
                onShowAccounts = mock(),
                onUserSettingsSelected = mock(),
                onOpenAppInfo = mock(),
                onSendLogs = mock(),
                onAccountSelected = onAccountSelected,
                onStartVerification = onVerificationStarted ?: mock(),
                onCloseRoom = mock(),
            )
    }

    private fun containRoomListElementViewModelsFor(roomIds: List<RoomId>) =
        KoMatcher<List<RoomListElementViewModel>> { list ->
            MatcherResult(
                roomIds.all { roomId -> list.any { element -> element.roomId == roomId } },
                {
                    "RoomListElementViewModel with ids [${
                        roomIds.filterNot { roomId -> list.any { element -> element.roomId == roomId } }
                            .joinToString { it.full }
                    }] not found"
                },
                {
                    "RoomListElementViewModel with ids [${
                        roomIds.filterNot { roomId -> list.any { element -> element.roomId == roomId } }
                            .joinToString { it.full }
                    }] not found"
                },
            )
        }

    private fun roomUser(roomId: RoomId, userId: UserId) =
        RoomUser(roomId, userId, "user1", memberEvent(roomId, userId))

    private fun memberEvent(roomId: RoomId, sender: UserId) =
        StateEvent(
            content = MemberEventContent(membership = Membership.JOIN),
            id = EventId("1"),
            sender = sender,
            roomId = roomId,
            originTimestamp = 0L,
            stateKey = "",
        )

    private fun spaceChildEvent(spaceId: RoomId, containedId: RoomId) =
        StateEvent(
            content = ChildEventContent(via = setOf()),
            id = EventId(""),
            sender = user1,
            roomId = spaceId,
            originTimestamp = 0L,
            stateKey = containedId.full,
        )
}
