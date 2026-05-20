package at.ac.tuwien.sepr.groupphase.backend

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import electionguard.ballot.DecryptedTallyOrBallot
import electionguard.ballot.ElectionInitialized
import electionguard.ballot.EncryptedBallot
import electionguard.ballot.Manifest
import electionguard.ballot.PlaintextBallot
import electionguard.ballot.makeElectionConfig
import electionguard.core.ElGamalPublicKey
import electionguard.core.productionGroup
import electionguard.decrypt.DecryptingTrusteeDoerre
import electionguard.decrypt.DecryptorDoerre
import electionguard.decrypt.Guardians
import electionguard.encrypt.Encryptor
import electionguard.encrypt.submit
import electionguard.json2.ManifestJson
import electionguard.json2.publishJson
import electionguard.keyceremony.KeyCeremonyTrustee
import electionguard.keyceremony.keyCeremonyExchange
import electionguard.tally.AccumulateTally
import electionguard.util.ErrorMessages
import kotlinx.serialization.json.Json
import org.springframework.stereotype.Service
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

data class ElectionContainer(
    val manifest: Manifest,
    val initialized: ElectionInitialized,
    val encryptor: Encryptor,
    val secretKey: KeyCeremonyTrustee
)
@Service
class ElectionGuardService {

    private val tallyAccumulator = AtomicReference<AccumulateTally>()
    fun initializeElection(toCreate: ElectionCreateDto): ElectionContainer {
        val manifest = createManifest(toCreate)
        val (initialized, secretKey) = keyCeremony(manifest)
        val encryptor = createEncryptor(initialized, manifest)
        return ElectionContainer(manifest, initialized, encryptor, secretKey)
    }
    fun createManifest(request: ElectionCreateDto): Manifest {
        val candidates: List<Manifest.Candidate> = request.questions().flatMap { question ->
            question.options().map { option ->
                Manifest.Candidate(
                    candidateId = "candidate-${option.text.lowercase().replace(" ", "_")}",
                    name = option.text, partyId = null, imageUri = null, isWriteIn = false
                )
            }
        }

        val contests: List<Manifest.ContestDescription> = request.questions().mapIndexed { index, question ->
            val questionType = when (question.type) {
                QuestionType.SINGLE_CHOICE -> Manifest.VoteVariationType.one_of_m
                QuestionType.MULTIPLE_CHOICE -> Manifest.VoteVariationType.n_of_m
                else -> Manifest.VoteVariationType.other
            }

            val selections = question.options.mapIndexed { optIndex, option ->
                Manifest.SelectionDescription(
                    selectionId = "q${index + 1}-selection-${optIndex + 1}",
                    sequenceOrder = optIndex + 1,
                    candidateId = "cand-${option.text.lowercase().replace(" ", "_")}"
                )
            }

            Manifest.ContestDescription(
                contestId = "question-${index + 1}",
                sequenceOrder = index + 1,
                geopoliticalUnitId = "internet-unit",
                voteVariation = questionType,
                numberElected = 1, //number of winners, might need to change later
                votesAllowed = question.maxChoices,
                name = question.text,
                selections = selections,
                ballotTitle = request.title,
                ballotSubtitle = if (questionType == Manifest.VoteVariationType.one_of_m) "Select one" else "Select up to ${question.maxChoices}",
                optionSelectionLimit = 1
            )

        }

        val manifest = Manifest(
            electionScopeId = UUID.randomUUID().toString(),
            specVersion = "2.0",
            electionType = Manifest.ElectionType.general,
            startDate = request.startAt.toString(),
            endDate = request.endAt.toString(),
            geopoliticalUnits = listOf(
                Manifest.GeopoliticalUnit(
                    geopoliticalUnitId = "internet-unit",
                    name = "Global Internet",
                    type = Manifest.ReportingUnitType.unknown,
                    contactInformation = null
                )
            ),
            parties = emptyList(),
            candidates = candidates,
            contests = contests,
            ballotStyles = listOf(
                Manifest.BallotStyle("style-1", listOf("internet-unit"), partyIds = emptyList(), imageUri = null)
            ),
            name = listOf(Manifest.Language("My election", "en")),
            contactInformation = Manifest.ContactInformation(
                "admin@example.com",
                addressLine = listOf("example-city"),
                email = "admin@example.com",
                phone = "admin-phone-nr"
            )
        )
        return manifest
    }

    fun keyCeremony(manifest: Manifest): Pair<ElectionInitialized, KeyCeremonyTrustee> {
        val groupConstants = productionGroup().constants
        val jsonManifestBytes =
            Json.encodeToString(ManifestJson.serializer(), manifest.publishJson()).encodeToByteArray()

        val electionConfig = makeElectionConfig(
            configVersion = "v2.0.0",
            constants = groupConstants,
            numberOfGuardians = 1,
            quorum = 1,
            manifestBytes = jsonManifestBytes,
            chainConfirmationCodes = false,
            baux0 = ByteArray(0)
        )

        val group = productionGroup()

        val adminTrustee = KeyCeremonyTrustee(
            group = group,
            id = "admin-trustee-1",
            xCoordinate = 1,
            nguardians = 1,
            quorum = 1
        )

        val results = when (val keyCeremonyResult = keyCeremonyExchange(listOf(adminTrustee))) {
            is Ok -> keyCeremonyResult.value
            is Err -> throw IllegalStateException("Ceremony Failed: ${keyCeremonyResult.error}")
        }

        val electionInitialized = results.makeElectionInitialized(
            config = electionConfig
        )

        return Pair(electionInitialized, adminTrustee)
    }

    fun createEncryptor(electionInitialized: ElectionInitialized, manifest: Manifest): Encryptor {
        val jointPublicKey = electionInitialized.jointPublicKey
        val group = productionGroup()

        val encryptor = Encryptor(
            group = group,
            manifest = manifest,
            jointPublicKey = ElGamalPublicKey(jointPublicKey),
            extendedBaseHash = electionInitialized.extendedBaseHash,
            encryptingDevice = "admin-tablet-001"
        )
        return encryptor
    }

    fun createTally(container: ElectionContainer) : AccumulateTally {
         return AccumulateTally(
            group = container.encryptor.group,
            manifest = container.encryptor.manifest,
            name = "Official-Election-Tally",
            extendedBaseHash = container.encryptor.extendedBaseHash,
            jointPublicKey = container.encryptor.jointPublicKey
        )
    }

    fun encrypt(container: ElectionContainer, tally: AccumulateTally, plaintext: PlaintextBallot): String {
        val errors = ErrorMessages("EncryptionErrors")

        val ciphertextBallot =
            container.encryptor.encrypt(plaintext, ByteArray(0), errors) ?: throw Exception("Encryption failed: $errors")
        val encryptedBallot = ciphertextBallot.submit(EncryptedBallot.BallotState.CAST)
        val success = tally.addCastBallot(encryptedBallot, errors)
        if (!success) {
            throw Exception("Failed to add ballot to tally: $errors")
        }
        return ciphertextBallot.confirmationCode.toString()
    }

    fun decrypt(
        tallyAccumulator: AccumulateTally,
        adminTrustee: KeyCeremonyTrustee,
        electionInitialized: ElectionInitialized
    ): DecryptedTallyOrBallot? {
        val encryptedTally = tallyAccumulator.build()

        val adminDecryptionTrustee = DecryptingTrusteeDoerre(
            id = adminTrustee.id,
            xCoordinate = adminTrustee.xCoordinate,
            publicKey = electionInitialized.guardians[0].publicKey(),
            keyShare = adminTrustee.computeSecretKeyShare()
        )

        val decryptor = DecryptorDoerre(
            group = tallyAccumulator.group,
            extendedBaseHash = tallyAccumulator.extendedBaseHash,
            jointPublicKey = tallyAccumulator.jointPublicKey,
            guardians = Guardians(tallyAccumulator.group, listOf(electionInitialized.guardians[0])),
            decryptingTrustees = listOf(adminDecryptionTrustee)
        )

        val errorMessages = ErrorMessages("DecryptionErrors")
        val decryptedTally = with(decryptor) {
            encryptedTally.decrypt(errorMessages)
        }

        return decryptedTally
    }
}