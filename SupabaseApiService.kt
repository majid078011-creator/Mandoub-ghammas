package com.example.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApiService {

    @GET(SupabaseSchema.Tables.CATEGORIES)
    suspend fun pingConnection(
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1
    ): Response<List<IdOnlyDto>>

    // ---- Categories ----
    @GET(SupabaseSchema.Tables.CATEGORIES)
    suspend fun getCategories(
        @Query("select") select: String = "*",
        @Query("order") order: String = "sort_order.asc,name.asc"
    ): Response<List<CategoryDto>>

    @Headers("Prefer: return=representation")
    @POST(SupabaseSchema.Tables.CATEGORIES)
    suspend fun createCategory(
        @Body body: UpsertCategoryRequest
    ): Response<List<CategoryDto>>

    @Headers("Prefer: return=representation")
    @PATCH(SupabaseSchema.Tables.CATEGORIES)
    suspend fun updateCategory(
        @Query("id") idFilter: String,
        @Body body: UpsertCategoryRequest
    ): Response<List<CategoryDto>>

    @DELETE(SupabaseSchema.Tables.CATEGORIES)
    suspend fun deleteCategory(
        @Query("id") idFilter: String
    ): Response<Unit>

    // ---- Products ----
    @GET(SupabaseSchema.Tables.PRODUCTS)
    suspend fun getProducts(
        @Query("select") select: String = "*",
        @Query("order") order: String = "name.asc"
    ): Response<List<ProductDto>>

    @Headers("Prefer: return=representation")
    @POST(SupabaseSchema.Tables.PRODUCTS)
    suspend fun createProduct(
        @Body body: UpsertProductRequest
    ): Response<List<ProductDto>>

    @Headers("Prefer: return=representation")
    @PATCH(SupabaseSchema.Tables.PRODUCTS)
    suspend fun updateProduct(
        @Query("id") idFilter: String,
        @Body body: UpsertProductRequest
    ): Response<List<ProductDto>>

    @Headers("Prefer: return=representation")
    @PATCH(SupabaseSchema.Tables.PRODUCTS)
    suspend fun patchProductPriceAndStock(
        @Query("id") idFilter: String,
        @Body body: UpdateProductPriceStockRequest
    ): Response<List<ProductDto>>

    @DELETE(SupabaseSchema.Tables.PRODUCTS)
    suspend fun deleteProduct(
        @Query("id") idFilter: String
    ): Response<Unit>

    // ---- Product Reviews ----
    @GET(SupabaseSchema.Tables.REVIEWS)
    suspend fun getReviews(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ProductReviewDto>>

    @GET(SupabaseSchema.Tables.REVIEWS)
    suspend fun getReviewsForProduct(
        @Query("product_id") productFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ProductReviewDto>>

    @Headers("Prefer: return=representation")
    @POST(SupabaseSchema.Tables.REVIEWS)
    suspend fun createReview(
        @Body body: CreateProductReviewRequest
    ): Response<List<ProductReviewDto>>

    // ---- Delivery Zones ----
    @GET(SupabaseSchema.Tables.DELIVERY_ZONES)
    suspend fun getDeliveryZones(
        @Query("select") select: String = "*",
        @Query("order") order: String = "name.asc"
    ): Response<List<DeliveryZoneDto>>

    @Headers("Prefer: return=representation")
    @POST(SupabaseSchema.Tables.DELIVERY_ZONES)
    suspend fun createDeliveryZone(
        @Body body: UpsertZoneRequest
    ): Response<List<DeliveryZoneDto>>

    @Headers("Prefer: return=representation")
    @PATCH(SupabaseSchema.Tables.DELIVERY_ZONES)
    suspend fun updateDeliveryZone(
        @Query("id") idFilter: String,
        @Body body: UpsertZoneRequest
    ): Response<List<DeliveryZoneDto>>

    @DELETE(SupabaseSchema.Tables.DELIVERY_ZONES)
    suspend fun deleteDeliveryZone(
        @Query("id") idFilter: String
    ): Response<Unit>

    // ---- Orders ----
    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrders(
        @Query("select") select: String = "*,order_items(*),delivery_zones(name),couriers(full_name,phone)",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrdersByIds(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*,order_items(*),delivery_zones(name),couriers(full_name,phone)",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrdersByPhone(
        @Query("customer_phone") phoneFilter: String,
        @Query("select") select: String = "*,order_items(*),delivery_zones(name),couriers(full_name,phone)",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrdersForCourier(
        @Query("courier_id") courierFilter: String,
        @Query("select") select: String = "*,order_items(*),delivery_zones(name)",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrdersPlain(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrdersByIdsPlain(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrdersByPhonePlain(
        @Query("customer_phone") phoneFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun getOrdersForCourierPlain(
        @Query("courier_id") courierFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<OrderDto>>

    @Headers("Prefer: return=representation")
    @PATCH(SupabaseSchema.Tables.ORDERS)
    suspend fun assignOrderCourier(
        @Query("id") idFilter: String,
        @Body body: AssignOrderCourierRequest,
        @Query("select") select: String = "*,order_items(*),delivery_zones(name),couriers(full_name,phone)"
    ): Response<List<OrderDto>>

    // ---- Couriers & Profiles ----
    @GET(SupabaseSchema.Tables.COURIERS)
    suspend fun getCouriers(
        @Query("select") select: String = "id,full_name,phone,is_available,is_sharing_location,current_lat,current_lng,active_orders_count,last_location_at",
        @Query("order") order: String = "full_name.asc"
    ): Response<List<CourierDto>>

    @GET(SupabaseSchema.Tables.COURIERS)
    suspend fun getCourierById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "id,full_name,phone,is_available,is_sharing_location,current_lat,current_lng,active_orders_count,last_location_at"
    ): Response<List<CourierDto>>

    @GET(SupabaseSchema.Tables.ORDERS)
    suspend fun checkOrdersReadable(
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1
    ): Response<ResponseBody>

    @GET(SupabaseSchema.Tables.COURIERS)
    suspend fun checkCouriersReadable(
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1
    ): Response<ResponseBody>

    @GET(SupabaseSchema.Tables.PROFILES)
    suspend fun getProfileRaw(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*"
    ): Response<ResponseBody>

    // ---- RPCs ----
    @POST("rpc/${SupabaseSchema.Rpc.CREATE_CUSTOMER_ORDER}")
    suspend fun createCustomerOrder(
        @Body request: CreateCustomerOrderRpcRequest
    ): Response<ResponseBody>

    @POST("rpc/${SupabaseSchema.Rpc.UPDATE_ORDER_STATUS}")
    suspend fun updateOrderStatus(
        @Body request: UpdateOrderStatusV2Request
    ): Response<ResponseBody>

    @POST("rpc/${SupabaseSchema.Rpc.CREATE_ORDER_AND_ASSIGN}")
    suspend fun createOrderAndAssign(
        @Body request: CreateOrderRpcRequest
    ): Response<OrderDto>

    @POST("rpc/${SupabaseSchema.Rpc.COURIER_LOGIN}")
    suspend fun courierLogin(
        @Body request: LoginRpcRequest
    ): Response<LoginRpcResponse>

    @POST("rpc/${SupabaseSchema.Rpc.ADMIN_LOGIN}")
    suspend fun adminLogin(
        @Body request: LoginRpcRequest
    ): Response<LoginRpcResponse>

    @POST("rpc/${SupabaseSchema.Rpc.UPDATE_COURIER_STATUS}")
    suspend fun updateCourierStatus(
        @Body request: UpdateCourierStatusRequest
    ): Response<CourierDto>

    @POST("rpc/${SupabaseSchema.Rpc.COURIER_UPDATE_ORDER_STATUS}")
    suspend fun courierUpdateOrderStatus(
        @Body request: UpdateOrderStatusRequest
    ): Response<OrderDto>

    @POST("rpc/${SupabaseSchema.Rpc.ADMIN_CREATE_COURIER}")
    suspend fun adminCreateCourier(
        @Body request: AdminCreateCourierRequest
    ): Response<CourierDto>

    @POST("rpc/${SupabaseSchema.Rpc.ADMIN_RETRY_ASSIGN_ORDER}")
    suspend fun adminRetryAssignOrder(
        @Body request: RetryAssignOrderRequest
    ): Response<OrderDto>
}
