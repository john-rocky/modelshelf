/*
 * Copyright 2025 Google LLC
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

package com.google.ai.edge.gallery.common

import androidx.core.net.toUri
import net.openid.appauth.AuthorizationServiceConfiguration

object ProjectConfig {
  const val privacyPolicyUrl = "https://john-rocky.github.io/modelshelf/privacy.html"

  // Hugging Face Client ID.
  //
  const val clientId = "REPLACE_WITH_YOUR_CLIENT_ID_IN_HUGGINGFACE_APP"

  // Registered redirect URI.
  //
  // The scheme needs to match the
  // "android.defaultConfig.manifestPlaceholders["appAuthRedirectScheme"]" field in
  // "build.gradle.kts".
  const val redirectUri = "REPLACE_WITH_YOUR_REDIRECT_URI_IN_HUGGINGFACE_APP"

  // OAuth 2.0 Endpoints (Authorization + Token Exchange)
  private const val authEndpoint = "https://huggingface.co/oauth/authorize"
  private const val tokenEndpoint = "https://huggingface.co/oauth/token"

  // OAuth service configuration (AppAuth library requires this)
  val authServiceConfig =
    AuthorizationServiceConfiguration(
      authEndpoint.toUri(), // Authorization endpoint
      tokenEndpoint.toUri(), // Token exchange endpoint
    )

  /**
   * Model Shelf: whether this build has a Hugging Face OAuth app, that is [clientId] and
   * [redirectUri] are set instead of the placeholders above. Without one, Hugging Face's sign-in
   * page would refuse the client id, so the app does not start the sign-in.
   */
  val isHuggingFaceSignInSetUp: Boolean
    get() = isSetUp(clientId = clientId, redirectUri = redirectUri)

  internal fun isSetUp(clientId: String, redirectUri: String): Boolean =
    listOf(clientId, redirectUri).all { it.isNotBlank() && !it.startsWith(PLACEHOLDER_PREFIX) }

  private const val PLACEHOLDER_PREFIX = "REPLACE_WITH"
}
