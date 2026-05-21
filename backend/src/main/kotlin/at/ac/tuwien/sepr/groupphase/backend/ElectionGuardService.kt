package at.ac.tuwien.sepr.groupphase.backend

import at.ac.tuwien.sepr.groupphase.backend.dto.ElectionCreateDto
import at.ac.tuwien.sepr.groupphase.backend.entity.QuestionType
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import electionguard.ballot.*
import electionguard.core.ElGamalPublicKey
import electionguard.core.productionGroup
import electionguard.decrypt.DecryptingTrusteeDoerre
import electionguard.decrypt.DecryptorDoerre
import electionguard.decrypt.Guardians
import electionguard.encrypt.Encryptor
import electionguard.encrypt.submit
import electionguard.json2.*
import electionguard.keyceremony.KeyCeremonyTrustee
import electionguard.keyceremony.keyCeremonyExchange
import electionguard.tally.AccumulateTally
import electionguard.util.ErrorMessages
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import org.springframework.stereotype.Service
import java.util.*
import at.ac.tuwien.sepr.groupphase.backend.dto.SecretKeyDto;
data class ElectionContainer(
    val manifest: Manifest,
    val initialized: ElectionInitialized,
    val configuration: ElectionConfig,
) {
    fun toJson(): String {
        return buildJsonObject {
            put("manifest", Json.encodeToJsonElement(manifest.publishJson()))
            put("initialized", Json.encodeToJsonElement(initialized.publishJson()))
            put("configuration", Json.encodeToJsonElement(configuration.publishJson()))
        }.toString()
    }

    //method needs to be static because we need to call it before the ElectionContainer even exists
    companion object {
        @JvmStatic
        fun fromJson(json: String): ElectionContainer {
            val container = Json.parseToJsonElement(json).jsonObject

            val manifest = Json.decodeFromJsonElement(ManifestJson.serializer(), container["manifest"]!!).import()
            val configuration = requireNotNull(
                    Json.decodeFromJsonElement(ElectionConfigJson.serializer(), container["configuration"]!!).import(productionGroup().constants,
                        Json.encodeToString(ManifestJson.serializer(), manifest.publishJson()).encodeToByteArray(),
                        ErrorMessages("Error occurred while deserializing the configuration json"))
                    )
            val initialized = requireNotNull(
                    Json.decodeFromJsonElement(ElectionInitializedJson.serializer(), container["initialized"]!!).import(productionGroup(),
                        configuration, ErrorMessages("Error occurred while deserializing the configuration json")),
                    { "Error occurred while deserializing the initialized json" }
                )
            return ElectionContainer(manifest, initialized, configuration)
        }
    }
}
@Service
class ElectionGuardService {
    fun initializeElection(toCreate: ElectionCreateDto): Pair<ElectionContainer, KeyCeremonyTrustee> {
        val manifest = createManifest(toCreate)
        val (initialized, secretKey, configuration) = keyCeremony(manifest)
        return Pair(ElectionContainer(manifest, initialized, configuration), secretKey)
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

    fun keyCeremony(manifest: Manifest): Triple<ElectionInitialized, KeyCeremonyTrustee, ElectionConfig> {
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

        return Triple(electionInitialized, adminTrustee, electionConfig)
    }

    private fun createEncryptor(electionInitialized: ElectionInitialized, manifest: Manifest): Encryptor {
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
         val encryptor: Encryptor = createEncryptor(container.initialized, container.manifest)
         return AccumulateTally(
            group = encryptor.group,
            manifest = encryptor.manifest,
            name = "Official-Election-Tally",
            extendedBaseHash = encryptor.extendedBaseHash,
            jointPublicKey = encryptor.jointPublicKey
        )
    }

    fun encrypt(container: ElectionContainer, plaintext: PlaintextBallot): Pair<EncryptedBallot, String> {
        val encryptor: Encryptor = createEncryptor(container.initialized, container.manifest)
        val errors = ErrorMessages("EncryptionErrors")

        val ciphertextBallot =
            encryptor.encrypt(plaintext, ByteArray(0), errors) ?: throw Exception("Encryption failed: $errors")
        val encryptedBallot = ciphertextBallot.submit(EncryptedBallot.BallotState.CAST)
        return Pair(encryptedBallot, ciphertextBallot.confirmationCode.toString())
    }

    fun decrypt(
        tallyAccumulator: AccumulateTally,
        secretKeyDto: SecretKeyDto,
        electionInitialized: ElectionInitialized
    ): DecryptedTallyOrBallot? {

        val encryptedTally = tallyAccumulator.build()
        val adminTrustee = createKeyCeremonyTrustee(secretKeyDto)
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

    private fun createKeyCeremonyTrustee(secretKeyDto: SecretKeyDto) :  KeyCeremonyTrustee{
        val keyCeremonyTrustee = KeyCeremonyTrustee(
            group = productionGroup(),
            id = secretKeyDto.id,
            xCoordinate = secretKeyDto.xcoordinate,
            nguardians = secretKeyDto.nguardians,
            quorum = secretKeyDto.quorum
        )
        return keyCeremonyTrustee
    }
}