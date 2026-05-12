package com.ssafy.anvi.feature.entry.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.core.network.NetworkClient
import com.ssafy.anvi.feature.entry.data.dto.EntryAuthLoginRequest
import com.ssafy.anvi.feature.entry.data.dto.EntryAuthLoginResponse
import com.ssafy.anvi.feature.entry.data.remote.EntryAuthApi

class EntryAuthRepositoryImpl(
    private val api: EntryAuthApi = NetworkClient.retrofit.create(EntryAuthApi::class.java)
) : EntryAuthRepository {
    private val gson = Gson()

    override suspend fun login(accessUrl: String, pinCode: String): Result<EntryAuthLoginResponse> {
        return runCatching {
            val response = api.login(
                accessUrl = accessUrl,
                request = EntryAuthLoginRequest(pinCode = pinCode)
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                return@runCatching body.data
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "로그인 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    private fun parseErrorBody(rawErrorBody: String?): ApiResponse<Unit>? {
        if (rawErrorBody.isNullOrBlank()) return null

        return runCatching {
            val type = object : TypeToken<ApiResponse<Unit>>() {}.type
            gson.fromJson<ApiResponse<Unit>>(rawErrorBody, type)
        }.getOrNull()
    }
}
