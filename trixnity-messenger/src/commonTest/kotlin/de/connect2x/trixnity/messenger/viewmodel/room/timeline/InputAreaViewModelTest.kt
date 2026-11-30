package de.connect2x.trixnity.messenger.viewmodel.room.timeline

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.essenty.lifecycle.destroy
import de.connect2x.trixnity.client.MatrixClient
import de.connect2x.trixnity.client.media.MediaService
import de.connect2x.trixnity.client.room.RoomService
import de.connect2x.trixnity.client.room.message.MessageBuilder
import de.connect2x.trixnity.client.room.message.text
import de.connect2x.trixnity.client.store.Room
import de.connect2x.trixnity.client.store.RoomOutboxMessage
import de.connect2x.trixnity.client.store.RoomUser
import de.connect2x.trixnity.client.store.TimelineEvent
import de.connect2x.trixnity.client.user.PowerLevel
import de.connect2x.trixnity.client.user.UserService
import de.connect2x.trixnity.clientserverapi.client.MatrixClientServerApiClient
import de.connect2x.trixnity.clientserverapi.client.RoomApiClient
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent.MessageEvent
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent.StateEvent
import de.connect2x.trixnity.core.model.events.MessageEventContent
import de.connect2x.trixnity.core.model.events.RoomEventContent
import de.connect2x.trixnity.core.model.events.m.room.MemberEventContent
import de.connect2x.trixnity.core.model.events.m.room.Membership
import de.connect2x.trixnity.core.model.events.m.room.PowerLevelsEventContent
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import de.connect2x.trixnity.messenger.MatrixMessengerAccountSettingsBase
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.configureTestLogging
import de.connect2x.trixnity.messenger.createTestDefaultTrixnityMessengerModules
import de.connect2x.trixnity.messenger.eventually
import de.connect2x.trixnity.messenger.resetMocks
import de.connect2x.trixnity.messenger.testMatrixClientViewModelContext
import de.connect2x.trixnity.messenger.util.InMemoryPlatformMedia
import de.connect2x.trixnity.messenger.viewmodel.media.AudioRecorderViewModel
import de.connect2x.trixnity.utils.toByteArrayFlow
import dev.mokkery.answering.BlockingAnsweringScope
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verifySuspend
import io.kotest.matchers.collections.shouldContainOnly
import io.kotest.matchers.shouldBe
import io.ktor.utils.io.core.*
import kotlin.reflect.KClass
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@Suppress("NonAsciiCharacters")
class InputAreaViewModelTest {

    private val roomId = RoomId("!room1")
    private val ourUserId = UserId("bob", "localhost")

    val matrixClientMock = mock<MatrixClient>()

    val roomServiceMock = mock<RoomService>()

    val userServiceMock = mock<UserService>()

    val mediaServiceMock = mock<MediaService>()

    val matrixClientServerApiClientMock = mock<MatrixClientServerApiClient>()

    val roomsApiClientMock = mock<RoomApiClient>()

    val audioRecorder = mock<AudioRecorderViewModel>()

    val audioRecordingArea = mock<AudioRecordingAreaViewModel>()

    val audioRecordingAreaViewModelFactory = mock<AudioRecordingAreaViewModelFactory>()

    private var canSendEventMocker: BlockingAnsweringScope<Flow<Boolean>>

    private val onMessageEditFinishedMock = mock<Function2<RoomId, EventId, Unit>>()
    private val onMessageReplToFinishedMock = mock<Function2<RoomId, EventId, Unit>>()

    private var allRoomUsersMock: BlockingAnsweringScope<Flow<Map<UserId, Flow<RoomUser?>>?>>

    val eventId = EventId("0")
    val aliceUserId = UserId("@alice:hallo.com")
    val aliceRoomUser = roomUser(aliceUserId, "Alice")
    val bobRoomUser = roomUser(ourUserId, "Bob") // our == bob
    val alvinUserId = UserId("@alvin:example.org")
    val alvinRoomUser = roomUser(alvinUserId, "Alvin")
    val alvin2UserId = UserId("@alvin:example.orgg")
    val alvin2RoomUser = roomUser(alvin2UserId, "Alvina")
    val zoopUserId = UserId("@completelyDifferent:anotherplanet")
    val zoopRoomUser = roomUser(zoopUserId, "Zoop")
    val messageEvent =
        MessageEvent(
            content = RoomMessageEventContent.TextBased.Text("Hello"),
            id = eventId,
            sender = aliceUserId,
            roomId = roomId,
            originTimestamp = 0L,
        )

    var formattedBody: String? = null
    var body = ""

    var draftMessage: MutableStateFlow<RoomOutboxMessage<*>?> = MutableStateFlow(null)

    val powerLevel = flowOf(PowerLevel.User(0L))
    var step = 1L
    val powerLevelEventContent =
        MutableStateFlow(
            StateEvent(
                content = PowerLevelsEventContent(),
                id = EventId("eventId"),
                sender = aliceUserId,
                roomId = roomId,
                originTimestamp = step * 100,
                unsigned = null,
                stateKey = "",
            )
        )

    init {
        resetMocks(
            matrixClientMock,
            roomServiceMock,
            userServiceMock,
            mediaServiceMock,
            matrixClientServerApiClientMock,
            roomsApiClientMock,
            onMessageEditFinishedMock,
            onMessageReplToFinishedMock,
            audioRecorder,
            audioRecordingArea,
            audioRecordingAreaViewModelFactory,
        )
        every { matrixClientMock.di } returns
            koinApplication {
                    modules(
                        module {
                            single { roomServiceMock }
                            single { userServiceMock }
                            single { mediaServiceMock }
                        }
                    )
                }
                .koin
        every { matrixClientMock.userId } returns ourUserId
        every { matrixClientMock.api } returns matrixClientServerApiClientMock
        every { matrixClientServerApiClientMock.room } returns roomsApiClientMock

        canSendEventMocker = every { userServiceMock.canSendEvent(any(), any<KClass<out RoomEventContent>>()) }

        canSendEventMocker returns flowOf(true)
        everySuspend { roomServiceMock.sendMessage(roomId, any(), any()) } returns ""
        every { roomServiceMock.getTimelineEvent(any(), eventId, any()) } returns
            flowOf(
                TimelineEvent(
                    event = messageEvent,
                    content = Result.success(RoomMessageEventContent.TextBased.Text("Hello")),
                    previousEventId = null,
                    nextEventId = null,
                    gap = null,
                )
            )
        every { roomServiceMock.getById(roomId) } returns MutableStateFlow(Room(roomId, isDirect = true))
        allRoomUsersMock = every { userServiceMock.getAll(roomId) }
        allRoomUsersMock returns
            MutableStateFlow(
                mapOf(
                    aliceUserId to flowOf(aliceRoomUser),
                    alvinUserId to flowOf(alvinRoomUser),
                    ourUserId to flowOf(bobRoomUser),
                    zoopUserId to flowOf(zoopRoomUser),
                )
            )
        every { userServiceMock.getById(roomId, aliceUserId) } returns MutableStateFlow(aliceRoomUser)
        every { userServiceMock.getById(roomId, alvinUserId) } returns MutableStateFlow(alvinRoomUser)
        every { userServiceMock.getById(roomId, alvin2UserId) } returns MutableStateFlow(alvin2RoomUser)
        every { userServiceMock.getPowerLevel(any(), any()) } returns powerLevel
        every { onMessageEditFinishedMock.invoke(any(), any()) } returns Unit
        every { onMessageReplToFinishedMock.invoke(any(), any()) } returns Unit

        every { roomServiceMock.getDraftMessage(any()) } returns draftMessage

        everySuspend { roomServiceMock.setDraftMessage(any(), any(), any()) } calls
            {
                val builder = it.arg<(suspend MessageBuilder.() -> Unit)>(2)
                val content = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, ourUserId).build(builder)
                requireNotNull(content) { "you must add some sort of content to set a draft" }
                draftMessage.value =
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
                "0"
            }
        everySuspend { roomServiceMock.deleteDraftMessage(any()) } calls { draftMessage.value = null }
        every { roomServiceMock.getState(roomId, PowerLevelsEventContent::class, any()) } returns powerLevelEventContent

        every { audioRecordingAreaViewModelFactory.create(any(), any(), any(), any(), any()) } returns
            audioRecordingArea
        every { audioRecordingArea.recorder } returns audioRecorder
        everySuspend { audioRecorder.complete() } returns Unit

        everySuspend { roomServiceMock.sendMessage(any(), any(), any()) } calls
            {
                val roomId = it.arg<RoomId>(0)
                val builderFunction = it.arg<suspend MessageBuilder.() -> Unit>(2)
                val builder = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, ourUserId)
                val message = builder.build(builderFunction)

                if (message is RoomMessageEventContent.TextBased) {
                    formattedBody = message.formattedBody
                    body = message.body
                }

                ""
            }

        everySuspend { roomServiceMock.sendDraftMessage(any()) } calls
            {
                val content = draftMessage.value?.content
                if (content != null) {
                    if (content is RoomMessageEventContent.TextBased) {
                        body = content.body
                        formattedBody = content.formattedBody
                    }
                    draftMessage.value = null
                }
                "0"
            }

        everySuspend {
            mediaServiceMock.getThumbnail(any(), any(), any(), any(), any(), any(), any(), onProgress = any(), any())
        } returns Result.success(InMemoryPlatformMedia("image".toByteArray().toByteArrayFlow()))

        everySuspend { roomsApiClientMock.setTyping(any(), any(), any(), any()) } returns Result.success(Unit)
    }

    @BeforeTest
    fun setup() {
        configureTestLogging()
    }

    @Test
    fun `not allow sending when message is empty`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        eventually(300.milliseconds) {
            cut.textField.textValue shouldBe ""
            cut.isSendEnabled.replayCache[0] shouldBe false
        }
    }

    @Test
    fun `allow sending when message is not empty`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("a")
        eventually(300.milliseconds) {
            cut.isAllowedToSendMessages.value shouldBe true
            cut.isSendEnabled.replayCache[0] shouldBe true
        }
        cut.textField.update("")

        eventually(300.milliseconds) { cut.isSendEnabled.replayCache[0] shouldBe false }
    }

    @Test
    fun `not allow to send messages when the own power level is too low`() = runTest {
        canSendEventMocker returns flowOf(false)
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("I want to write!")

        eventually(300.milliseconds) { cut.isAllowedToSendMessages.value shouldBe false }
    }

    @Test
    fun `show the original message text and focus the input area when a message is edited`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        eventually(300.milliseconds) {
            cut.isReplace.value shouldBe false
            cut.textField.textValue shouldBe ""
        }

        cut.replaceMessage(roomId, eventId)

        eventually(300.milliseconds) {
            cut.isReplace.value shouldBe true
            cut.textField.textValue shouldBe "Hello"
        }
    }

    @Test
    fun `replace an existing message when an edited message is sent`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.replaceMessage(roomId, eventId)

        eventually(300.milliseconds) { cut.isReplace.value shouldBe true }

        cut.textField.update("Hello World!")
        cut.sendMessage()

        eventually(300.milliseconds) {
            cut.isReplace.value shouldBe false
            cut.textField.textValue shouldBe ""
        }

        verify { onMessageEditFinishedMock.invoke(roomId, eventId) }
    }

    @Test
    fun `reset the input area when editing a message is cancelled`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.replaceMessage(roomId, eventId)

        eventually(300.milliseconds) { cut.isReplace.value shouldBe true }

        cut.cancelReplace()

        eventually(300.milliseconds) {
            cut.isReplace.value shouldBe false
            cut.textField.textValue shouldBe ""
        }

        verify { onMessageEditFinishedMock.invoke(roomId, eventId) }
    }

    @Test
    fun `set 'is typing' when message was changed and is not empty`() = runTest {
        var setTypingWasCalled = false
        everySuspend { roomsApiClientMock.setTyping(roomId, ourUserId, true, any()) } calls
            {
                setTypingWasCalled = true
                Result.success(Unit)
            }

        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("a")

        eventually(300.milliseconds) { setTypingWasCalled shouldBe true }
    }

    @Test
    fun `keep 'is typing' when message changes at least once every 3 seconds`() = runTest {
        var setTypingCancelWasCalled = false
        everySuspend { roomsApiClientMock.setTyping(any(), any(), false, any()) } calls
            {
                setTypingCancelWasCalled = true
                Result.success(Unit)
            }
        everySuspend { roomsApiClientMock.setTyping(any(), any(), true, any()) } returns Result.success(Unit)

        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("a")

        delay(2.seconds)
        setTypingCancelWasCalled shouldBe false

        cut.textField.update("ab")

        delay(2.seconds)
        setTypingCancelWasCalled shouldBe false

        cut.textField.update("abc")
        delay(2.seconds)

        setTypingCancelWasCalled shouldBe false

        delay(1.seconds)
        yield()
        setTypingCancelWasCalled shouldBe true
    }

    @Test
    fun `set isNotTyping when the message is cleared`() = runTest {
        var setTypingCancelWasCalled = false
        everySuspend { roomsApiClientMock.setTyping(any(), any(), false, any()) } calls
            {
                setTypingCancelWasCalled = true
                Result.success(Unit)
            }
        everySuspend { roomsApiClientMock.setTyping(any(), any(), true, any()) } returns Result.success(Unit)

        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("a")

        eventually(300.milliseconds) { setTypingCancelWasCalled shouldBe false }
        delay(100.milliseconds)

        cut.textField.update("")

        eventually(300.milliseconds) { setTypingCancelWasCalled shouldBe true }
    }

    @Test
    fun `set 'is not typing' when the message has been sent`() = runTest {
        var setTypingCancelWasCalled = false
        everySuspend { roomsApiClientMock.setTyping(any(), any(), false, any()) } calls
            {
                setTypingCancelWasCalled = true
                Result.success(Unit)
            }
        everySuspend { roomsApiClientMock.setTyping(any(), any(), true, any()) } returns Result.success(Unit)

        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("a")

        eventually(300.milliseconds) { setTypingCancelWasCalled shouldBe false }
        delay(100.milliseconds)

        cut.sendMessage()

        eventually(300.milliseconds) { setTypingCancelWasCalled shouldBe true }
    }

    @Test
    fun `set the list of potential mentions to null when the message does not prompt it`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! at")

        eventually(300.milliseconds) { cut.suggestedMentions.value shouldBe null }
    }

    @Test
    fun `set the list of potential mentions to the users matching the prefix of the message's reference`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! @Al", IntRange(10, 10))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId, alvinUserId)
        }

        cut.textField.update("Hello! @Ali", IntRange(11, 11))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId)
        }

        cut.textField.update("Hello! @Alin", IntRange(12, 12))

        eventually(300.milliseconds) { cut.suggestedMentions.value shouldBe emptyList() }
    }

    @Test
    fun `set the list of potential mentions to users matching the prefix of the message's reference regardless of case`() =
        runTest {
            val cut = inputAreaViewModel()
            subscribe(cut)

            cut.textField.update("Hello! @al", IntRange(10, 10))

            eventually(300.milliseconds) {
                cut.suggestedMentions.value
                    ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                    ?.map { it.userId } shouldBe listOf(aliceUserId, alvinUserId)
            }
        }

    @Test
    fun `not return own user name in the list of potential mentions`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! @Bo", IntRange(10, 10))

        eventually(300.milliseconds) { cut.suggestedMentions.value shouldBe emptyList() }
    }

    @Test
    fun `consider multiline messages when computing the list of potential mentions`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello!\n\nThis is great.\n@Zoo", IntRange(30, 30))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(zoopUserId)
        }
    }

    @Test
    fun `compute a list of all room users when the referenced name prefix is empty`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! @", IntRange(8, 8))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId, alvinUserId, zoopUserId)
        }
        cut.textField.update("Hello! \n\n@", IntRange(12, 12))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId, alvinUserId, zoopUserId)
        }
    }

    @Test
    fun `also search for users in the Matrix ID in room's potential user list`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! @compl", IntRange(13, 13))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(zoopUserId)
        }

        cut.textField.update("Hello! @another", IntRange(15, 15))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(zoopUserId)
        }
    }

    @Test
    fun `also consider mentions by containment`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! @ce and @Zoop", IntRange(10, 10)) // search in name

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId)
        }

        cut.textField.update("Hello! @pla and @Zoop", IntRange(11, 11)) // search in userId

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(zoopUserId)
        }
    }

    @Test
    fun `search at the current message's position for possible mentions`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! @Ali it goes on...")

        eventually(300.milliseconds) { cut.suggestedMentions.value shouldBe null }

        cut.textField.update("Hello! @Ali it goes on...", IntRange(11, 11))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId)
        }

        cut.textField.update("Hello! @Ali it goes on...", IntRange(10, 10))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId, alvinUserId)
        }

        cut.textField.update("Hello!\n @Ali it goes on...", IntRange(12, 12))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(aliceUserId)
        }

        cut.textField.update("Hello!\n @Ali @Zoo it goes on...", IntRange(17, 17))

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(zoopUserId)
        }
    }

    @Test
    fun `set the loading flag correctly true when still loading and false when loading has finished`() = runTest {
        val roomUsers = MutableSharedFlow<Map<UserId, Flow<RoomUser>>>()
        allRoomUsersMock returns
            roomUsers.transform {
                delay(50.milliseconds)
                emit(it)
            }

        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hello! @compl", IntRange(13, 13))

        eventually(300.milliseconds) {
            cut.suggestedMentionsLoading.value shouldBe true
            cut.suggestedMentions.value shouldBe null
        }

        roomUsers.emit(mapOf(zoopUserId to flowOf(zoopRoomUser)))

        eventually(300.milliseconds) {
            cut.suggestedMentionsLoading.value shouldBe false
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldBe listOf(zoopUserId)
        }
    }

    @Test
    fun `set the currently selected user's id when the cursor is not at the end`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(50.milliseconds)

        cut.textField.update("@Ali", IntRange(4, 4))
        delay(50.milliseconds)

        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "${aliceUserId.full} "

        cut.textField.update("Hello! @Ali", IntRange(11, 11))
        delay(50.milliseconds)

        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "Hello! ${aliceUserId.full} "

        cut.textField.update("Hello! @Ali something more", IntRange(11, 11))
        delay(50.milliseconds)

        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "Hello! ${aliceUserId.full} something more"

        cut.textField.update("Hello!\n\nHola.\n@Ali something more", IntRange(18, 18))
        delay(50.milliseconds)

        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "Hello!\n\nHola.\n${aliceUserId.full} something more"
    }

    @Test
    fun `find the right replacement target in a message line with several at's`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("@Ali @Zo @Alv", IntRange(8, 8))

        delay(50.milliseconds)
        cut.selectMention(zoopUserId.full)

        eventually(300.milliseconds) { cut.textField.textValue shouldBe "@Ali ${zoopUserId.full} @Alv" }

        cut.textField.update("@Ali\n @Ali\n @Ali @Zo @Alv\n @Alv", IntRange(20, 20))

        delay(50.milliseconds)
        cut.selectMention(zoopUserId.full)

        eventually(300.milliseconds) {
            cut.textField.textValue shouldBe "@Ali\n @Ali\n @Ali ${zoopUserId.full} @Alv\n @Alv"
        }
    }

    @Test
    fun `selectMention » add whitespace before mention if preceding text does not end with whitespace`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(50.milliseconds)

        cut.textField.update("Hello@Ali", IntRange(9, 9))
        delay(50.milliseconds)

        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "Hello ${aliceUserId.full} "
        cut.textField.selectionValue shouldBe IntRange(23, 23)
    }

    @Test
    fun `selectMention » not add whitespace before mention when preceding text ends with whitespace or is blank or at start`() =
        runTest {
            val cut = inputAreaViewModel()
            subscribe(cut)
            delay(50.milliseconds)

            // At start of text
            cut.textField.update("@Ali", IntRange(4, 4))
            delay(50.milliseconds)
            cut.selectMention(aliceUserId.full)
            cut.textField.textValue shouldBe "${aliceUserId.full} "
            cut.textField.selectionValue shouldBe IntRange(17, 17)

            // Preceded by space
            cut.textField.update("Hello @Ali", IntRange(10, 10))
            delay(50.milliseconds)
            cut.selectMention(aliceUserId.full)
            cut.textField.textValue shouldBe "Hello ${aliceUserId.full} "
            cut.textField.selectionValue shouldBe IntRange(23, 23)

            // Preceded by newline
            cut.textField.update("Hello\n@Ali", IntRange(10, 10))
            delay(50.milliseconds)
            cut.selectMention(aliceUserId.full)
            cut.textField.textValue shouldBe "Hello\n${aliceUserId.full} "
            cut.textField.selectionValue shouldBe IntRange(23, 23)

            // Preceded by tab
            cut.textField.update("Hello\t@Ali", IntRange(10, 10))
            delay(50.milliseconds)
            cut.selectMention(aliceUserId.full)
            cut.textField.textValue shouldBe "Hello\t${aliceUserId.full} "
            cut.textField.selectionValue shouldBe IntRange(23, 23)

            // Preceded only by whitespace (blank textBefore)
            cut.textField.update("   @Ali", IntRange(7, 7))
            delay(50.milliseconds)
            cut.selectMention(aliceUserId.full)
            cut.textField.textValue shouldBe "   ${aliceUserId.full} "
            cut.textField.selectionValue shouldBe IntRange(20, 20)
        }

    @Test
    fun `selectMention » preserve trailing text and place cursor after inserted trailing space`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(50.milliseconds)

        // Without whitespace before and text after not starting with whitespace
        cut.textField.update("Hey@Ali, how are you?", IntRange(7, 7))
        delay(50.milliseconds)
        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "Hey ${aliceUserId.full} , how are you?"
        cut.textField.selectionValue shouldBe IntRange(22, 22)

        // With whitespace before and text after not starting with whitespace
        cut.textField.update("Hey @Ali, how are you?", IntRange(8, 8))
        delay(50.milliseconds)
        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "Hey ${aliceUserId.full} , how are you?"
        cut.textField.selectionValue shouldBe IntRange(22, 22)

        // With text after starting with whitespace
        cut.textField.update("Hey @Ali how are you?", IntRange(8, 8))
        delay(50.milliseconds)
        cut.selectMention(aliceUserId.full)
        cut.textField.textValue shouldBe "Hey ${aliceUserId.full} how are you?"
        cut.textField.selectionValue shouldBe IntRange(21, 21)
    }

    @Test
    fun `selectMention » add whitespace before if needed and whitespace after for room mention`() = runTest {
        val powerLevel = PowerLevel.User(50L)
        every { userServiceMock.getPowerLevel(roomId, any()) } returns flowOf(powerLevel)

        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(300.milliseconds)

        // Preceded by text without whitespace
        cut.textField.update("Announcement@roo", IntRange(16, 16))
        eventually(300.milliseconds) { cut.suggestedMentions.value?.any { it.id == "@room" } shouldBe true }
        cut.selectMention("@room")
        cut.textField.textValue shouldBe "Announcement @room "
        cut.textField.selectionValue shouldBe IntRange(19, 19)

        // At start of text
        cut.textField.update("@roo", IntRange(4, 4))
        eventually(300.milliseconds) { cut.suggestedMentions.value?.any { it.id == "@room" } shouldBe true }
        cut.selectMention("@room")
        cut.textField.textValue shouldBe "@room "
        cut.textField.selectionValue shouldBe IntRange(6, 6)
    }

    @Test
    fun `ignore a replacement where no 'at' can be found`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("@Ali Zo Alv", IntRange(7, 7))

        cut.selectMention(zoopUserId.full)

        eventually(300.milliseconds) { cut.textField.textValue shouldBe "@Ali Zo Alv" }
    }

    @Test
    fun `convert markdown to HTML`() = runTest {
        val markdown =
            """
            # The train station and Sony

            ## Origins

            There once was an amazing train station. It was so amazing that people in Germany began to say

            > I only understand train station

            But then the Playstation arrived and people adopted it *fast* so the Deutsche Bahn gave up and neglected
            the development of their railway network.

            ## Story time

            One day the people of the Playstation started adopting other forms of media such as YouTube. Due to 
            its relation to Tubes through whom trains drive, YouTube encourage people to embrace trains again.

            The Playstation overlords didn't like **that** 😠 so they started filing copyright cases on YouTube.
            This annoyed the following people:

            - the pirates as they couldn't sail now
            - the airports as they were overfilled with pirates now

            So ✨ `the coders` ✨ started greeting the world for which they used magic glyphs Computers could understand
            for example:

            ```
            fun main() {
                println("Hello World 👋👋👋")
            }
            ```

            The empire of Playstation however is based on a group of coders developing the devilish Unix flavour.
            The republic of Germany does not rely on them due to ~~ancient~~ traditionally proven technology for which the people of
            the Tube mock them. There are three Locations which get endorsed by them for their advanced technology:

            1. North America
            2. China
            3. Baltics

            The Deutsch Bahn didn't like that. So they rolled out the Deutschlandticket and began modernising their
            infrastructure. This way the people of the Tube are able to produce more Europe Transport > America Transport
            video and ignore the technological issues. 
                            
            At this point I forgot what the story was about but I markdown complete now. 
            Hope you had a good read? It's mostly non-sense
            Checkout [Tammy](https://gitlab.com/connect2x/tammy) btw :^)
            """
                .trimIndent()

        val html =
            """
            <h1>The train station and Sony</h1><h2>Origins</h2><p>There once was an amazing train station. It was so amazing that people in Germany began to say</p><blockquote><p>I only understand train station</p></blockquote><p>But then the Playstation arrived and people adopted it <em>fast</em> so the Deutsche Bahn gave up and neglected
            <br />the development of their railway network.</p><h2>Story time</h2><p>One day the people of the Playstation started adopting other forms of media such as YouTube. Due to 
            <br />its relation to Tubes through whom trains drive, YouTube encourage people to embrace trains again.</p><p>The Playstation overlords didn't like <strong>that</strong> 😠 so they started filing copyright cases on YouTube.
            <br />This annoyed the following people:</p><ul><li>the pirates as they couldn't sail now</li><li>the airports as they were overfilled with pirates now</li></ul><p>So ✨ <code>the coders</code> ✨ started greeting the world for which they used magic glyphs Computers could understand
            <br />for example:</p><pre><code>fun main() {
                println(&quot;Hello World 👋👋👋&quot;)
            }
            </code></pre><p>The empire of Playstation however is based on a group of coders developing the devilish Unix flavour.
            <br />The republic of Germany does not rely on them due to <del>ancient</del> traditionally proven technology for which the people of
            <br />the Tube mock them. There are three Locations which get endorsed by them for their advanced technology:</p><ol><li>North America</li><li>China</li><li>Baltics</li></ol><p>The Deutsch Bahn didn't like that. So they rolled out the Deutschlandticket and began modernising their
            <br />infrastructure. This way the people of the Tube are able to produce more Europe Transport &gt; America Transport
            <br />video and ignore the technological issues.</p><p>At this point I forgot what the story was about but I markdown complete now. 
            <br />Hope you had a good read? It's mostly non-sense
            <br />Checkout <a href="https://gitlab.com/connect2x/tammy">Tammy</a> btw :^)</p>
            """
                .trimIndent()
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update(markdown)

        eventually(300.milliseconds) {
            cut.textField.textValue shouldBe markdown
            cut.isSendEnabled.value shouldBe true
        }

        cut.sendMessage()

        eventually(3000.milliseconds) {
            body shouldBe markdown
            formattedBody shouldBe html
        }
    }

    @Test
    fun `convert message with only one Link to HTML properly`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("https://en.m.wikipedia.org/wiki/The_Rise_and_Fall_of_D.O.D.O.")

        eventually(300.milliseconds) { cut.isSendEnabled.value shouldBe true }

        cut.sendMessage()

        eventually(300.milliseconds) {
            body shouldBe "https://en.m.wikipedia.org/wiki/The_Rise_and_Fall_of_D.O.D.O."
            formattedBody shouldBe
                "<p><a href=\"https://en.m.wikipedia.org/wiki/The_Rise_and_Fall_of_D.O.D.O\">https://en.m.wikipedia.org/wiki/The_Rise_and_Fall_of_D.O.D.O</a>.</p>"
        }
    }

    @Test
    fun `convert mentions with text inbetween into anchor tags`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update(
            "Hiii ${aliceUserId.full} und ${alvinUserId.full}\nund ${alvin2UserId.full} und ${alvinUserId.full} zusammen!"
        )

        eventually(300.milliseconds) { cut.isSendEnabled.value shouldBe true }

        cut.sendMessage()

        eventually(300.milliseconds) {
            println(formattedBody)
            formattedBody shouldBe
                """
                <p>Hiii <a href="matrix:u/alice:hallo.com">Alice</a> und <a href="matrix:u/alvin:example.org">Alvin</a>
                <br />und <a href="matrix:u/alvin:example.orgg">Alvina</a> und <a href="matrix:u/alvin:example.org">Alvin</a> zusammen!</p>
                """
                    .trimIndent()
        }
    }

    @Test
    fun `convert single mention into anchor tag`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update(aliceUserId.full)

        eventually(300.milliseconds) { cut.isSendEnabled.value shouldBe true }

        cut.sendMessage()

        eventually(300.milliseconds) {
            formattedBody shouldBe """<p><a href="matrix:u/alice:hallo.com">Alice</a></p>"""
        }
    }

    @Test
    fun `convert mentions without text inbetween into anchor tags`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("${aliceUserId.full} ${alvinUserId.full} hii!")

        eventually(300.milliseconds) { cut.isSendEnabled.value shouldBe true }

        cut.sendMessage()

        eventually(300.milliseconds) {
            formattedBody shouldBe
                """<p><a href="matrix:u/alice:hallo.com">Alice</a> <a href="matrix:u/alvin:example.org">Alvin</a> hii!</p>"""
        }
    }

    @Test
    fun `convert mention at the end`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Hi ${aliceUserId.full}")

        eventually(300.milliseconds) { cut.isSendEnabled.value shouldBe true }

        cut.sendMessage()

        eventually(300.milliseconds) {
            formattedBody shouldBe """<p>Hi <a href="matrix:u/alice:hallo.com">Alice</a></p>"""
        }
    }

    @Test
    fun `mentions » only curate listOfMentions at start of string if cursor is after sigil`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("@", 1..1)

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldContainOnly listOf(aliceUserId, alvinUserId, zoopUserId)
        }

        cut.textField.update("@", 0..0)

        eventually(300.milliseconds) { cut.suggestedMentions.value shouldBe null }
    }

    @Test
    fun `mentions » only curate listOfMentions at end of string if cursor is after sigil`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.textField.update("Allu @", 6..6)

        eventually(300.milliseconds) {
            cut.suggestedMentions.value
                ?.map { (it as InputAreaViewModel.SuggestedMention.User).user }
                ?.map { it.userId } shouldContainOnly listOf(aliceUserId, alvinUserId, zoopUserId)
        }

        cut.textField.update("Allu @", 5..5)

        eventually(300.milliseconds) { cut.suggestedMentions.value shouldBe null }
    }

    @Test
    fun `draft Message is loaded into text field on creation`() = runTest {
        roomServiceMock.setDraftMessage(roomId) { text("champagner") }

        val cut = inputAreaViewModel()
        subscribe(cut)

        eventually(300.milliseconds) { cut.textField.textValue shouldBe "champagner" }
    }

    @Test
    fun `draft Message is updated automatically with text field`() = runTest {
        roomServiceMock.setDraftMessage(roomId) { text("hi") }

        val cut = inputAreaViewModel()
        subscribe(cut)

        delay(20)

        cut.textField.update("bye")

        eventually(3.seconds) {
            (draftMessage.value?.content as? RoomMessageEventContent.TextBased)?.body shouldBe "bye"
        }
    }

    @Test
    fun `previous DraftMessage is deleted when saving empty draft`() = runTest {
        roomServiceMock.setDraftMessage(roomId) { text("hi") }

        val cut = inputAreaViewModel()
        subscribe(cut)

        delay(20)

        cut.textField.update("")

        eventually(3.seconds) { draftMessage.value shouldBe null }
    }

    @Test
    fun `previous DraftMessage is deleted when destroying viewmodel`() = runTest {
        val lifecycleRegistry = LifecycleRegistry()
        lifecycleRegistry.create()

        val cut = inputAreaViewModel(lifecycleRegistry)
        subscribe(cut)

        delay(20)

        roomServiceMock.setDraftMessage(roomId) { text("hi") }

        delay(20)

        lifecycleRegistry.destroy()

        eventually(500.milliseconds) { draftMessage.value shouldBe null }
    }

    @Test
    fun `audio » when starting to edit a message then complete audio recording`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)

        cut.replaceMessage(roomId, eventId)

        delay(300.milliseconds)

        verifySuspend { audioRecorder.complete() }
    }

    @Test
    fun `room mention » should add entry in list of potential mentions if power level is matched`() = runTest {
        val powerLevel = PowerLevel.User(50L)
        every { userServiceMock.getPowerLevel(roomId, any()) } returns flowOf(powerLevel)

        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(300.milliseconds)

        cut.textField.update("@", 1..1)

        eventually(300.milliseconds) {
            cut.suggestedMentions.value?.filterIsInstance<InputAreaViewModel.SuggestedMention.AllRoomMembers>()?.map {
                it.id
            } shouldBe listOf("@room")
        }

        cut.textField.update("@roo", 4..4)

        eventually(300.milliseconds) {
            cut.suggestedMentions.value?.filterIsInstance<InputAreaViewModel.SuggestedMention.AllRoomMembers>()?.map {
                it.id
            } shouldBe listOf("@room")
        }
    }

    @Test
    fun `room mention » should not be shown in list of potential mentions if power level too low`() = runTest {
        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(300.milliseconds)

        cut.textField.update("@", 1..1)

        eventually(300.milliseconds) {
            cut.suggestedMentions.value?.filterIsInstance<InputAreaViewModel.SuggestedMention.AllRoomMembers>()?.map {
                it.id
            } shouldBe emptyList()
        }

        cut.textField.update("@roo", 4..4)

        eventually(300.milliseconds) {
            cut.suggestedMentions.value?.filterIsInstance<InputAreaViewModel.SuggestedMention.AllRoomMembers>()?.map {
                it.id
            } shouldBe emptyList()
        }
    }

    @Test
    fun `room mention » should not add entry in list if fully typed out already`() = runTest {
        val powerLevel = PowerLevel.User(50L)
        every { userServiceMock.getPowerLevel(roomId, any()) } returns flowOf(powerLevel)

        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(300.milliseconds)

        cut.textField.update("@room", 5..5)

        eventually(300.milliseconds) {
            cut.suggestedMentions.value?.filterIsInstance<InputAreaViewModel.SuggestedMention.AllRoomMembers>()?.map {
                it.id
            } shouldBe emptyList()
        }
    }

    @Test
    fun `room mention » set room mention property to true if format is correct`() = runTest {
        val powerLevel = PowerLevel.User(50L)
        every { userServiceMock.getPowerLevel(roomId, any()) } returns flowOf(powerLevel)

        var capturedContent: MessageEventContent? = null

        everySuspend { roomServiceMock.setDraftMessage(any(), any(), any()) } calls
            {
                val (_, _, builderArg) = it.args
                val builder = builderArg as (suspend MessageBuilder.() -> Unit)
                val content = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, ourUserId).build(builder)
                capturedContent = content
                ""
            }

        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(300.milliseconds)

        cut.textField.update("@room", 6..6)
        delay(300.milliseconds)
        cut.sendMessage()
        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe true

        cut.textField.update("Hi everyone @room", 6..6)
        delay(300.milliseconds)
        cut.sendMessage()
        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe true

        cut.textField.update("@room I greet you all", 6..6)
        delay(300.milliseconds)
        cut.sendMessage()
        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe true

        cut.textField.update("Hello @room I hope you all have a great day!", 6..6)
        delay(300.milliseconds)
        cut.sendMessage()
        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe true
    }

    @Test
    fun `room mention » should not set room mention property if incorrect format`() = runTest {
        val powerLevel = PowerLevel.User(50L)
        every { userServiceMock.getPowerLevel(roomId, any()) } returns flowOf(powerLevel)

        var capturedContent: MessageEventContent? = null

        everySuspend { roomServiceMock.setDraftMessage(any(), any(), any()) } calls
            {
                val (_, _, builderArg) = it.args
                val builder = builderArg as (suspend MessageBuilder.() -> Unit)
                val content = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, ourUserId).build(builder)
                capturedContent = content
                ""
            }

        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(300.milliseconds)

        cut.textField.update("living@room.mail.com", 20..20)
        delay(300.milliseconds)
        cut.sendMessage()
        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe false

        cut.textField.update("@room123", 6..6)
        delay(300.milliseconds)
        cut.sendMessage()
        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe false

        cut.textField.update("bath@room hello", 9..9)
        delay(300.milliseconds)
        cut.sendMessage()
        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe false
    }

    @Test
    fun `room mention » should not set room mention property to true when power level too low`() = runTest {
        var capturedContent: MessageEventContent? = null

        everySuspend { roomServiceMock.setDraftMessage(any(), any(), any()) } calls
            {
                val (_, _, builderArg) = it.args
                val builder = builderArg as (suspend MessageBuilder.() -> Unit)
                val content = MessageBuilder(roomId, roomServiceMock, mediaServiceMock, ourUserId).build(builder)
                capturedContent = content
                ""
            }

        val cut = inputAreaViewModel()
        subscribe(cut)
        delay(300.milliseconds)

        cut.textField.update("@room", 6..6)
        delay(300.milliseconds)
        cut.sendMessage()

        delay(300.milliseconds)
        capturedContent?.mentions?.room shouldBe false
    }

    private fun roomUser(userId: UserId, name: String) =
        RoomUser(
            roomId,
            userId,
            name,
            StateEvent(
                content = MemberEventContent(membership = Membership.JOIN),
                id = EventId("123"),
                sender = userId,
                roomId = roomId,
                originTimestamp = 0L,
                stateKey = "",
            ),
        )

    private suspend fun TestScope.inputAreaViewModel(
        lifecycleRegistry: LifecycleRegistry? = null
    ): InputAreaViewModelImpl {
        val di =
            koinApplication {
                    modules(
                        createTestDefaultTrixnityMessengerModules(mapOf(UserId("test", "server") to matrixClientMock)) +
                            module { single<AudioRecordingAreaViewModelFactory> { audioRecordingAreaViewModelFactory } }
                    )
                }
                .koin
        di.get<MatrixMessengerSettingsHolder>().create(UserId("test", "server"), MatrixMessengerAccountSettingsBase())
        return InputAreaViewModelImpl(
            viewModelContext =
                testMatrixClientViewModelContext(
                    di = di,
                    userId = UserId("test", "server"),
                    componentContext = DefaultComponentContext(lifecycleRegistry ?: LifecycleRegistry()),
                ),
            roomId = roomId,
            onMessageReplaceFinished = onMessageEditFinishedMock,
            onMessageReplyFinished = onMessageReplToFinishedMock,
            onShowAttachmentSendView = mock(),
            onOpenMention = mock(),
        )
    }

    private fun TestScope.subscribe(cut: InputAreaViewModelImpl) = backgroundScope.launch {
        launch { cut.isAllowedToSendMessages.collect() }
        launch { cut.isSendEnabled.collect() }
        launch { cut.showAttachmentSelectDialog.collect() }
        launch { cut.isReplace.collect() }
        launch { cut.isReply.collect() }
        launch { cut.suggestedMentions.collect() }
    }
}
