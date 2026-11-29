package com.example.data.remote

/**
 * خريطة الجداول والدوال (RPC) المرتبطة بمشروع Supabase الحالي.
 * تم تجميع كافة أسماء الجداول والدوال هنا لتطابق بنية قاعدة البيانات الموجودة دون أي افتراضات مبعثرة.
 */
object SupabaseSchema {

    // أسماء الجداول في Supabase (PostgREST)
    object Tables {
        const val CATEGORIES = "categories"
        const val PRODUCTS = "products"
        const val REVIEWS = "reviews"
        const val DELIVERY_ZONES = "delivery_zones"
        const val ORDERS = "orders"
        const val ORDER_ITEMS = "order_items"
        const val ORDER_STATUS_HISTORY = "order_status_history"
        const val COURIERS = "couriers"
        const val PROFILES = "profiles"
    }

    // أسماء دوال PostgreSQL (RPC) في Supabase
    object Rpc {
        /** دالة إنشاء طلب الزبون الموجودة فعلياً في قاعدة البيانات */
        const val CREATE_CUSTOMER_ORDER = "create_customer_order"

        /** دالة تحديث حالة الطلب الموجودة فعلياً في قاعدة البيانات */
        const val UPDATE_ORDER_STATUS = "update_order_status"

        /** إنشاء الطلب وحساب الأسعار والمخزون على الخادم ثم إسناده لأقرب مندوب متاح */
        const val CREATE_ORDER_AND_ASSIGN = "create_order_and_assign_nearest"

        /** تسجيل دخول المندوب برقم الهاتف وكلمة المرور */
        const val COURIER_LOGIN = "courier_login"

        /** تسجيل دخول المدير برقم الهاتف/المعرف وكلمة المرور */
        const val ADMIN_LOGIN = "admin_login"

        /** تحديث حالة توفر المندوب وإحداثيات موقعه */
        const val UPDATE_COURIER_STATUS = "update_courier_status"

        /** تحديث حالة الطلب من قبل المندوب (قيد التجهيز، في الطريق، تم التوصيل) */
        const val COURIER_UPDATE_ORDER_STATUS = "courier_update_order_status"

        /** إنشاء حساب مندوب جديد مع كلمة مرور أولية مشفرة على الخادم */
        const val ADMIN_CREATE_COURIER = "admin_create_courier"

        /** إعادة محاولة التوزيع التلقائي للطلبات التي بانتظار التعيين */
        const val ADMIN_RETRY_ASSIGN_ORDER = "admin_retry_assign_order"
    }
}
