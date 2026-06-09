package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.HeaderMap
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class MtnMomoTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "token_type") val tokenType: String,
    @Json(name = "expires_in") val expiresIn: Long
)

@JsonClass(generateAdapter = true)
data class MtnMomoParty(
    @Json(name = "partyIdType") val partyIdType: String = "MSISDN",
    @Json(name = "partyId") val partyId: String
)

@JsonClass(generateAdapter = true)
data class MtnMomoTransferRequest(
    @Json(name = "amount") val amount: String,
    @Json(name = "currency") val currency: String = "RWF",
    @Json(name = "externalId") val externalId: String,
    @Json(name = "payee") val payee: MtnMomoParty,
    @Json(name = "payerMessage") val payerMessage: String = "Transfer from Time Earning app",
    @Json(name = "payeeNote") val payeeNote: String = "Focus Reward"
)

@JsonClass(generateAdapter = true)
data class MtnMomoRequestToPayRequest(
    @Json(name = "amount") val amount: String,
    @Json(name = "currency") val currency: String = "RWF",
    @Json(name = "externalId") val externalId: String,
    @Json(name = "payer") val payer: MtnMomoParty,
    @Json(name = "payerMessage") val payerMessage: String = "Deposit to Time Earning app",
    @Json(name = "payeeNote") val payeeNote: String = "Focus Credit"
)

interface MtnMomoService {
    @POST("collection/token/")
    suspend fun getCollectionToken(
        @Header("Ocp-Apim-Subscription-Key") subscriptionKey: String,
        @Header("Authorization") basicAuth: String
    ): Response<MtnMomoTokenResponse>

    @POST("collection/v1_0/requesttopay")
    suspend fun requestToPay(
        @HeaderMap headers: Map<String, String>,
        @Body request: MtnMomoRequestToPayRequest
    ): Response<Unit>

    @POST("disbursement/token/")
    suspend fun getDisbursementToken(
        @Header("Ocp-Apim-Subscription-Key") subscriptionKey: String,
        @Header("Authorization") basicAuth: String
    ): Response<MtnMomoTokenResponse>

    @POST("disbursement/v1_0/transfer")
    suspend fun transfer(
        @HeaderMap headers: Map<String, String>,
        @Body request: MtnMomoTransferRequest
    ): Response<Unit>
}
