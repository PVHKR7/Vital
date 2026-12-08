package com.mavik.vital.data.ai

import com.mavik.vital.data.analyses.AnalysisRepository
import com.mavik.vital.data.analyses.BodyAnalysis
import com.mavik.vital.data.days.DayRepository
import com.mavik.vital.data.measurements.MeasurementRepository
import com.mavik.vital.data.photos.PhotoStore
import com.mavik.vital.data.profile.ProfileRepository
import com.mavik.vital.data.sleep.SleepRepository
import com.mavik.vital.data.workouts.WorkoutRepository
import com.mavik.vital.domain.ai.AiChatRequest
import com.mavik.vital.domain.ai.AiClientFactory
import com.mavik.vital.domain.ai.AiPrompt
import com.mavik.vital.domain.ai.AiResult
import com.mavik.vital.domain.ai.LabeledPhoto
import com.mavik.vital.domain.ai.buildAnalysisPayload

class BodyAnalysisRunner(
    private val aiPrefs: AiPrefs,
    private val aiClientFactory: AiClientFactory,
    private val analysisRepository: AnalysisRepository,
    private val measurementRepository: MeasurementRepository,
    private val dayRepository: DayRepository,
    private val workoutRepository: WorkoutRepository,
    private val sleepRepository: SleepRepository,
    private val profileRepository: ProfileRepository,
    private val photoStore: PhotoStore,
) {
    suspend fun analyse(
        uid: String,
        includePhotos: Boolean,
    ): AiResult<BodyAnalysis> {
        val settings = aiPrefs.current()
        if (!settings.isConfigured) {
            return AiResult.Err("Set up an AI provider in Settings first")
        }
        val client = aiClientFactory.createOrNull()
            ?: return AiResult.Err("Set up an AI provider in Settings first")

        val measurements = measurementRepository.fetchAll(uid)
        if (measurements.size < 2) {
            return AiResult.Err("Need at least two check-ins to analyse")
        }
        val sorted = measurements.sortedBy { it.date }
        val latest = sorted.last()
        val previous = sorted[sorted.lastIndex - 1]

        val photos = mutableListOf<LabeledPhoto>()
        val canSendPhotos = includePhotos && settings.supportsImages == true
        if (canSendPhotos) {
            val shared = photoStore.sharedPoses(latest.date, previous.date)
            for (pose in shared) {
                photoStore.readJpegBytes(previous.date, pose)?.let {
                    photos += LabeledPhoto("${pose.label.lowercase()}, ${previous.date}", it)
                }
                photoStore.readJpegBytes(latest.date, pose)?.let {
                    photos += LabeledPhoto("${pose.label.lowercase()}, ${latest.date}", it)
                }
            }
            // Cap at 6 images (3 poses × 2 dates).
            while (photos.size > 6) photos.removeAt(photos.lastIndex)
        }

        val payload = buildAnalysisPayload(
            profile = profileRepository.get(uid),
            measurements = sorted,
            days = dayRepository.fetchAll(uid),
            workouts = workoutRepository.fetchAll(uid),
            sleep = sleepRepository.fetchAll(uid),
            photoBytes = photos,
        ) ?: return AiResult.Err("Need at least two check-ins to analyse")

        val chat = client.chat(
            AiChatRequest(
                systemPrompt = AiPrompt.SYSTEM,
                userText = payload.userText,
                imagesJpeg = payload.photos.map { it.jpeg },
            ),
        )
        return when (chat) {
            is AiResult.Err -> chat
            is AiResult.Ok -> {
                analysisRepository.save(
                    uid = uid,
                    checkInDate = latest.date,
                    comparedTo = previous.date,
                    provider = settings.format.id,
                    model = settings.model,
                    photosSent = chat.value.photosSent,
                    result = chat.value.parsed,
                )
                val saved = analysisRepository.get(uid, latest.date)
                    ?: BodyAnalysis(
                        checkInDate = latest.date,
                        comparedTo = previous.date,
                        provider = settings.format.id,
                        model = settings.model,
                        photosSent = chat.value.photosSent,
                        createdAt = null,
                        result = chat.value.parsed,
                    )
                AiResult.Ok(saved)
            }
        }
    }
}
