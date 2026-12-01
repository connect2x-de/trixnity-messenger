package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message

import de.connect2x.trixnity.client.room.RoomEventEncryptionServiceError
import de.connect2x.trixnity.client.store.TimelineEvent.TimelineEventContentError
import de.connect2x.trixnity.core.model.events.m.room.EncryptedMessageEventContent
import de.connect2x.trixnity.crypto.olm.MegolmEncryptionService
import de.connect2x.trixnity.messenger.i18n.I18n
import de.connect2x.trixnity.messenger.viewmodel.MatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementViewModel.Message
import org.koin.core.component.get

interface EncryptedErrorTimelineElementViewModel : Message<EncryptedMessageEventContent> {
    val error: String
}

interface EncryptedErrorTimelineElementViewModelFactory {
    fun create(
        viewModelContext: MatrixClientViewModelContext,
        error: Throwable,
    ): EncryptedErrorTimelineElementViewModel? {
        return EncryptedErrorTimelineElementViewModelImpl(viewModelContext, error)
    }

    companion object : EncryptedErrorTimelineElementViewModelFactory
}

class EncryptedErrorTimelineElementViewModelImpl(viewModelContext: MatrixClientViewModelContext, error: Throwable) :
    EncryptedErrorTimelineElementViewModel, MatrixClientViewModelContext by viewModelContext {
    private val i18n = get<I18n>()
    override val error =
        when (val timelineEventContentError = error as? TimelineEventContentError) {
            TimelineEventContentError.DecryptionAlgorithmNotSupported ->
                i18n.timelineElementDecryptionErrorAlgorithmNotSupported()
            is TimelineEventContentError.DecryptionError ->
                when (
                    val decryptMegolmError =
                        (timelineEventContentError.error as? RoomEventEncryptionServiceError)?.cause
                            as? MegolmEncryptionService.DecryptMegolmError
                ) {
                    is MegolmEncryptionService.DecryptMegolmError.MegolmKeyWithheld ->
                        i18n.timelineElementDecryptionErrorWithheld(decryptMegolmError.reason)
                    is MegolmEncryptionService.DecryptMegolmError.ValidationFailed,
                    is MegolmEncryptionService.DecryptMegolmError.CryptoDriverError,
                    is MegolmEncryptionService.DecryptMegolmError.DeserializationError,
                    is MegolmEncryptionService.DecryptMegolmError.MegolmKeyUnknownMessageIndex,
                    is MegolmEncryptionService.DecryptMegolmError.MegolmKeyNotFound,
                    null -> i18n.timelineElementDecryptionErrorGeneric(timelineEventContentError.error.message)
                }
            TimelineEventContentError.DecryptionTimeout -> i18n.timelineElementDecryptionErrorTimeout()
            TimelineEventContentError.NoContent -> i18n.timelineElementDecryptionErrorNoContent()
            null -> i18n.timelineElementDecryptionErrorGeneric(error.message)
        }
    override val isMentioned: Boolean = false
}
