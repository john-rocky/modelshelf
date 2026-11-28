/*
 * Copyright 2026 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.ai.edge.gallery.customtasks.smartalbum

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.ai.edge.gallery.data.Accelerator

data class IndexingProgressUpdate(
  val processedCount: Int = 0,
  val totalCount: Int = 0,
  val recentIndexedIds: List<String> = emptyList(),
  val isInitializing: Boolean = false,
)

/** Complete work persisted by version 52 without reading the photo library or loading a model. */
class SmartAlbumIndexingWorker(context: Context, params: WorkerParameters) :
  CoroutineWorker(context, params) {
  override suspend fun doWork(): Result = Result.success()

  companion object {
    const val KEY_MODEL_PATH = "key_smart_album_model_path"
    const val KEY_SOURCE = "key_smart_album_source"
    const val KEY_ACCELERATOR = "key_smart_album_accelerator"
    const val KEY_MAX_INPUT_SEQUENCE_LENGTH = "key_smart_album_max_input_sequence_length"
    const val KEY_VISION_TOKEN_BUDGET = "key_smart_album_vision_token_budget"
    const val KEY_VISION_ACCELERATOR = "key_smart_album_vision_accelerator"
    const val KEY_AUDIO_ACCELERATOR = "key_smart_album_audio_accelerator"
    const val PROGRESS_KEY_PROCESSED = "progress_processed"
    const val PROGRESS_KEY_TOTAL = "progress_total"
    const val PROGRESS_KEY_RECENT_IDS = "progress_recent_ids"
    const val PROGRESS_KEY_IS_INITIALIZING = "progress_is_initializing"

    const val UNIQUE_WORK_NAME_PREFIX = "smart_album_indexing_work_"

    fun enqueue(
      context: Context,
      modelPath: String,
      source: SmartAlbumSource = SmartAlbumSource.USER_PHOTOS,
      accelerator: Accelerator = Accelerator.GPU,
      forceRestart: Boolean = false,
      maxInputSequenceLength: Int = SmartAlbumViewModel.DEFAULT_MAX_INPUT_SEQUENCE_LENGTH,
      visionTokenBudget: Int = SmartAlbumViewModel.DEFAULT_VISION_TOKEN_BUDGET,
      visionAccelerator: Accelerator? = null,
      audioAccelerator: Accelerator? = null,
    ) {
      val dataPairs = buildList {
        add(KEY_MODEL_PATH to modelPath)
        add(KEY_SOURCE to source.rawValue)
        add(KEY_ACCELERATOR to accelerator.label)
        add(KEY_MAX_INPUT_SEQUENCE_LENGTH to maxInputSequenceLength)
        add(KEY_VISION_TOKEN_BUDGET to visionTokenBudget)
        if (visionAccelerator != null) {
          add(KEY_VISION_ACCELERATOR to visionAccelerator.label)
        }
        if (audioAccelerator != null) {
          add(KEY_AUDIO_ACCELERATOR to audioAccelerator.label)
        }
      }
      val workRequest =
        OneTimeWorkRequestBuilder<SmartAlbumIndexingWorker>()
          .setInputData(workDataOf(*dataPairs.toTypedArray()))
          .addTag(UNIQUE_WORK_NAME_PREFIX + source.rawValue)
          .build()

      WorkManager.getInstance(context)
        .enqueueUniqueWork(
          UNIQUE_WORK_NAME_PREFIX + source.rawValue,
          if (forceRestart) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
          workRequest,
        )
    }

    fun cancel(context: Context, source: SmartAlbumSource) {
      try {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME_PREFIX + source.rawValue)
      } catch (e: IllegalStateException) {
        // WorkManager may not be initialized in certain test environments.
      }
    }
  }
}
