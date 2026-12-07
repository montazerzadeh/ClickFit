package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

private const val TAG = "GoogleAiAuthHelper"

data class ConnectedGoogleAccount(
    val email: String,
    val displayName: String
)

object GoogleAiAuthHelper {
    suspend fun signInWithGoogle(activityContext: Context): Result<ConnectedGoogleAccount> {
        val credentialManager = CredentialManager.create(activityContext)
        val webClientId = activityContext.getString(R.string.default_web_client_id)

        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val response = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            extractGoogleAccount(response.credential)
        } catch (e: GetCredentialCancellationException) {
            Result.failure(Exception("ورود با حساب گوگل توسط کاربر لغو شد."))
        } catch (e: NoCredentialException) {
            // Fallback to GetGoogleIdOption without strict filter
            try {
                val idOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackReq = GetCredentialRequest.Builder()
                    .addCredentialOption(idOption)
                    .build()
                val res = credentialManager.getCredential(activityContext, fallbackReq)
                extractGoogleAccount(res.credential)
            } catch (fallbackEx: Exception) {
                Log.w(TAG, "No Google credential found on device", fallbackEx)
                Result.failure(
                    Exception(
                        "حساب جیمیل فعالی روی گوشی یافت نشد یا سرویس‌های گوگل در شبیه‌ساز در دسترس نیست. می‌توانید از دکمه ورود/ثبت‌نام در سایت زیر اقدام کنید و کلید API خود را وارد نمایید."
                    )
                )
            }
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google CredentialManager failed", e)
            Result.failure(
                Exception(
                    "اتصال جیمیل انجام نشد (${e.type}). می‌توانید مستقیماً از دکمه ورود/ثبت‌نام در سایت و وارد کردن کلید API استفاده کنید."
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Google sign-in error", e)
            Result.failure(
                Exception("خطا در اتصال جیمیل: ${e.localizedMessage ?: "نامشخص"}")
            )
        }
    }

    private fun extractGoogleAccount(credential: androidx.credentials.Credential): Result<ConnectedGoogleAccount> {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val email = googleCred.id
            val name = googleCred.displayName ?: email.substringBefore('@')
            return Result.success(ConnectedGoogleAccount(email = email, displayName = name))
        }
        return Result.failure(Exception("اطلاعات حساب گوگل قابل خواندن نبود."))
    }
}
