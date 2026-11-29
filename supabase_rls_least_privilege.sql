-- ============================================================================
-- سياسات أمان الصفوف (RLS) وصلاحيات أقل امتياز (Least Privilege) لتطبيق «مندوب غماس»
-- ============================================================================
-- يُنفّذ هذا السكربت في: Supabase Dashboard -> SQL Editor
-- لا يُنشئ أي جداول أو أعمدة جديدة، ولا يُغيّر منطق توزيع الطلبات الحالي.
-- ============================================================================

BEGIN;

-- ----------------------------------------------------------------------------
-- 1) تفعيل Row Level Security (RLS) على جميع الجداول
-- ----------------------------------------------------------------------------
ALTER TABLE public.categories           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.products             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.delivery_zones       ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.orders               ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.order_items          ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.order_status_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.couriers             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.profiles             ENABLE ROW LEVEL SECURITY;

-- ----------------------------------------------------------------------------
-- 2) سحب كافة الصلاحيات الافتراضية ثم منح أقل صلاحية لدور anon
--    - anon: SELECT فقط على الجداول العامة (categories, products, delivery_zones)
--    - anon: لا يملك أي صلاحية مباشرة على الجداول الحساسة
-- ----------------------------------------------------------------------------
REVOKE ALL ON TABLE
    public.categories,
    public.products,
    public.delivery_zones,
    public.orders,
    public.order_items,
    public.order_status_history,
    public.couriers,
    public.profiles
FROM PUBLIC, anon;

GRANT SELECT ON TABLE
    public.categories,
    public.products,
    public.delivery_zones
TO anon, authenticated;

-- صلاحيات المستخدمين المسجّلين (تخضع بالكامل لسياسات RLS أدناه)
GRANT INSERT, UPDATE, DELETE ON TABLE
    public.categories,
    public.products,
    public.delivery_zones
TO authenticated;

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE
    public.orders,
    public.order_items,
    public.order_status_history,
    public.couriers
TO authenticated;

GRANT SELECT, UPDATE ON TABLE
    public.profiles
TO authenticated;

-- ----------------------------------------------------------------------------
-- 3) إزالة السياسات القديمة المتضاربة (لتنفيذ آمن وقابل للتكرار)
-- ----------------------------------------------------------------------------
DO $$
DECLARE
    pol record;
BEGIN
    FOR pol IN
        SELECT schemaname, tablename, policyname
        FROM pg_policies
        WHERE schemaname = 'public'
          AND tablename IN (
              'categories',
              'products',
              'delivery_zones',
              'orders',
              'order_items',
              'order_status_history',
              'couriers',
              'profiles'
          )
    LOOP
        EXECUTE format(
            'DROP POLICY IF EXISTS %I ON %I.%I;',
            pol.policyname,
            pol.schemaname,
            pol.tablename
        );
    END LOOP;
END $$;

-- ----------------------------------------------------------------------------
-- 4) سياسات الجداول العامة (القراءة فقط للعناصر النشطة لدور anon)
-- ----------------------------------------------------------------------------

-- categories: قراءة الأقسام النشطة للجميع + إدارة كاملة للمدير
CREATE POLICY categories_public_read_active
    ON public.categories
    FOR SELECT
    TO anon, authenticated
    USING (is_active = true);

CREATE POLICY categories_admin_all
    ON public.categories
    FOR ALL
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    );

-- products: قراءة المنتجات النشطة للجميع + إدارة كاملة للمدير
CREATE POLICY products_public_read_active
    ON public.products
    FOR SELECT
    TO anon, authenticated
    USING (is_active = true);

CREATE POLICY products_admin_all
    ON public.products
    FOR ALL
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    );

-- delivery_zones: قراءة مناطق التوصيل النشطة للجميع + إدارة كاملة للمدير
CREATE POLICY delivery_zones_public_read_active
    ON public.delivery_zones
    FOR SELECT
    TO anon, authenticated
    USING (is_active = true);

CREATE POLICY delivery_zones_admin_all
    ON public.delivery_zones
    FOR ALL
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    );

-- ----------------------------------------------------------------------------
-- 5) سياسات الجداول الحساسة (حظر كامل لدور anon، والوصول للمصرح لهم فقط)
-- ----------------------------------------------------------------------------

-- profiles: كل مستخدم مسجّل يقرأ ملفه الشخصي فقط (دون تكرار RLS)
CREATE POLICY profiles_select_own
    ON public.profiles
    FOR SELECT
    TO authenticated
    USING (id = auth.uid());

CREATE POLICY profiles_update_own
    ON public.profiles
    FOR UPDATE
    TO authenticated
    USING (id = auth.uid())
    WITH CHECK (id = auth.uid());

-- couriers: المدير يدير المندوبين؛ المندوب يقرأ ويحدّث ملفه فقط
CREATE POLICY couriers_admin_all
    ON public.couriers
    FOR ALL
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    );

CREATE POLICY couriers_self_read
    ON public.couriers
    FOR SELECT
    TO authenticated
    USING (
        COALESCE(
            to_jsonb(couriers)->>'user_id',
            to_jsonb(couriers)->>'profile_id',
            id::text
        ) = auth.uid()::text
    );

CREATE POLICY couriers_self_update
    ON public.couriers
    FOR UPDATE
    TO authenticated
    USING (
        COALESCE(
            to_jsonb(couriers)->>'user_id',
            to_jsonb(couriers)->>'profile_id',
            id::text
        ) = auth.uid()::text
    )
    WITH CHECK (
        COALESCE(
            to_jsonb(couriers)->>'user_id',
            to_jsonb(couriers)->>'profile_id',
            id::text
        ) = auth.uid()::text
    );

-- orders: المدير يرى ويدير جميع الطلبات؛ المندوب يرى طلباته المسندة له فقط
CREATE POLICY orders_admin_all
    ON public.orders
    FOR ALL
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    );

CREATE POLICY orders_courier_read_assigned
    ON public.orders
    FOR SELECT
    TO authenticated
    USING (
        courier_id::text = auth.uid()::text
        OR EXISTS (
            SELECT 1 FROM public.couriers c
            WHERE c.id::text = orders.courier_id::text
              AND COALESCE(
                  to_jsonb(c)->>'user_id',
                  to_jsonb(c)->>'profile_id',
                  c.id::text
              ) = auth.uid()::text
        )
    );

-- order_items: المدير يرى ويدير الكل؛ المندوب يقرأ عناصر طلباته المسندة فقط
CREATE POLICY order_items_admin_all
    ON public.order_items
    FOR ALL
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    );

CREATE POLICY order_items_courier_read_assigned
    ON public.order_items
    FOR SELECT
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.orders o
            WHERE o.id = order_items.order_id
              AND (
                  o.courier_id::text = auth.uid()::text
                  OR EXISTS (
                      SELECT 1 FROM public.couriers c
                      WHERE c.id::text = o.courier_id::text
                        AND COALESCE(
                            to_jsonb(c)->>'user_id',
                            to_jsonb(c)->>'profile_id',
                            c.id::text
                        ) = auth.uid()::text
                  )
              )
        )
    );

-- order_status_history: المدير يرى ويدير الكل؛ المندوب يقرأ سجل طلباته المسندة فقط
CREATE POLICY order_status_history_admin_all
    ON public.order_status_history
    FOR ALL
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND lower(p.role) = 'admin'
        )
    );

CREATE POLICY order_status_history_courier_read_assigned
    ON public.order_status_history
    FOR SELECT
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.orders o
            WHERE o.id = order_status_history.order_id
              AND (
                  o.courier_id::text = auth.uid()::text
                  OR EXISTS (
                      SELECT 1 FROM public.couriers c
                      WHERE c.id::text = o.courier_id::text
                        AND COALESCE(
                            to_jsonb(c)->>'user_id',
                            to_jsonb(c)->>'profile_id',
                            c.id::text
                        ) = auth.uid()::text
                  )
              )
        )
    );

-- ----------------------------------------------------------------------------
-- 6) صلاحيات دوال RPC:
--    - create_customer_order: متاحة للزبون (anon و authenticated)
--    - update_order_status: متاحة للمستخدمين المسجلين فقط (authenticated)
-- ----------------------------------------------------------------------------
DO $$
DECLARE
    fn record;
BEGIN
    FOR fn IN
        SELECT p.oid, p.proname, pg_get_function_identity_arguments(p.oid) AS args
        FROM pg_proc p
        WHERE p.pronamespace = 'public'::regnamespace
          AND p.proname IN ('create_customer_order', 'update_order_status')
    LOOP
        IF fn.proname = 'create_customer_order' THEN
            EXECUTE format('REVOKE ALL ON FUNCTION public.%I(%s) FROM PUBLIC;', fn.proname, fn.args);
            EXECUTE format('GRANT EXECUTE ON FUNCTION public.%I(%s) TO anon, authenticated;', fn.proname, fn.args);
        ELSIF fn.proname = 'update_order_status' THEN
            EXECUTE format('REVOKE ALL ON FUNCTION public.%I(%s) FROM PUBLIC, anon;', fn.proname, fn.args);
            EXECUTE format('GRANT EXECUTE ON FUNCTION public.%I(%s) TO authenticated;', fn.proname, fn.args);
        END IF;
    END LOOP;
END $$;

COMMIT;

-- ----------------------------------------------------------------------------
-- 7) استعلامات التحقق بعد التنفيذ (للمراجعة فقط)
-- ----------------------------------------------------------------------------
-- التحقق من تفعيل RLS على الجداول:
SELECT tablename, rowsecurity
FROM pg_tables
WHERE schemaname = 'public'
  AND tablename IN (
      'categories', 'products', 'delivery_zones',
      'orders', 'order_items', 'order_status_history', 'couriers', 'profiles'
  )
ORDER BY tablename;

-- التحقق من صلاحيات دور anon على الجداول:
SELECT table_name, privilege_type
FROM information_schema.role_table_grants
WHERE table_schema = 'public'
  AND grantee = 'anon'
ORDER BY table_name, privilege_type;
