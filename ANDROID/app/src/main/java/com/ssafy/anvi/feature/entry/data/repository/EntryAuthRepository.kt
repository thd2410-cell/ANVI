package com.ssafy.anvi.feature.entry.data.repository

import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.feature.entry.data.dto.EntryAuthLoginResponse

// ui 계층이 retrofit 세부사항 없이 로그인만 요청할 수 있게 감쌈.
interface EntryAuthRepository {
    suspend fun login(accessUrl: String, pinCode: String): Result<EntryAuthLoginResponse>
}

// 서버 에러 코드와 메세지를 UI 계층까지 전달하는 예외 타입.
class EntryAuthException(
    val errorCode: String,
    override val message: String
) : IllegalStateException(message)
