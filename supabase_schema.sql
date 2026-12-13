-- ====================================================================
-- SENSE PRO (PRIORIZE SST) - ESQUEMA SUPABASE BLINDADO (ZERO-TRUST RLS)
-- ====================================================================
-- Execute este script no Editor SQL (SQL Editor) do seu painel Supabase.
-- ATENÇÃO: O bloco 0 executa DROP TABLE CASCADE para recriar as tabelas
-- do zero com políticas de RLS estritas, chaves estrangeiras e triggers
-- de proteção de assinatura.

-- 0. RECRIAÇÃO LIMPA DAS TABELAS E FUNÇÕES
DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
DROP FUNCTION IF EXISTS public.handle_new_user() CASCADE;
DROP FUNCTION IF EXISTS public.protect_user_billing_fields() CASCADE;

DROP TABLE IF EXISTS public.library_files CASCADE;
DROP TABLE IF EXISTS public.instructors CASCADE;
DROP TABLE IF EXISTS public.action_plans CASCADE;
DROP TABLE IF EXISTS public.inspections CASCADE;
DROP TABLE IF EXISTS public.asos CASCADE;
DROP TABLE IF EXISTS public.epi_deliveries CASCADE;
DROP TABLE IF EXISTS public.epis CASCADE;
DROP TABLE IF EXISTS public.norms CASCADE;
DROP TABLE IF EXISTS public.roles CASCADE;
DROP TABLE IF EXISTS public.sectors CASCADE;
DROP TABLE IF EXISTS public.collaborator_trainings CASCADE;
DROP TABLE IF EXISTS public.trainings CASCADE;
DROP TABLE IF EXISTS public.occurrences CASCADE;
DROP TABLE IF EXISTS public.collaborators CASCADE;
DROP TABLE IF EXISTS public.companies CASCADE;
DROP TABLE IF EXISTS public.usuarios CASCADE;

-- ====================================================================
-- 1. TABELA DE USUÁRIOS (com proteção contra auto-promoção para Premium)
-- ====================================================================
CREATE TABLE public.usuarios (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    nome TEXT NOT NULL,
    email TEXT NOT NULL,
    stripe_customer_id TEXT NOT NULL DEFAULT '',
    stripe_subscription_id TEXT NOT NULL DEFAULT '',
    is_premium BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    manual_override BOOLEAN NOT NULL DEFAULT FALSE,
    plan_type TEXT NOT NULL DEFAULT 'mensal',
    paid_amount TEXT NOT NULL DEFAULT '',
    billing_date TIMESTAMP WITH TIME ZONE,
    card_last4 VARCHAR(4) NOT NULL DEFAULT '',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

ALTER TABLE public.usuarios ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.usuarios FORCE ROW LEVEL SECURITY;

-- Bloqueia acesso anônimo e garante apenas operações permitidas ao usuário autenticado
REVOKE ALL ON public.usuarios FROM anon;
REVOKE ALL ON public.usuarios FROM authenticated;
GRANT SELECT, INSERT, UPDATE ON public.usuarios TO authenticated;

CREATE POLICY "usuarios_select_own" ON public.usuarios
    FOR SELECT
    TO authenticated
    USING (auth.uid() = id);

CREATE POLICY "usuarios_insert_own" ON public.usuarios
    FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = id);

CREATE POLICY "usuarios_update_own" ON public.usuarios
    FOR UPDATE
    TO authenticated
    USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id);

-- Trigger de segurança: impede que usuários autenticados alterem campos
-- de plano/assinatura ou e-mail via API cliente (apenas service_role ou SQL Editor/ADM podem alterar)
CREATE OR REPLACE FUNCTION public.protect_user_billing_fields()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    jwt_role TEXT := COALESCE(auth.role(), current_setting('request.jwt.claim.role', true), '');
BEGIN
    IF jwt_role = 'authenticated' THEN
        IF TG_OP = 'INSERT' THEN
            -- Força plano gratuito padrão no cadastro/upsert feito pelo app
            NEW.is_premium := FALSE;
            NEW.is_active := FALSE;
            NEW.manual_override := FALSE;
            NEW.plan_type := 'mensal';
            NEW.paid_amount := '';
            NEW.stripe_customer_id := '';
            NEW.stripe_subscription_id := '';
            NEW.billing_date := NULL;
            NEW.card_last4 := '';
        ELSIF TG_OP = 'UPDATE' THEN
            -- Impede adulteração dos campos financeiros e de assinatura
            IF NEW.is_premium IS DISTINCT FROM OLD.is_premium
               OR NEW.is_active IS DISTINCT FROM OLD.is_active
               OR NEW.manual_override IS DISTINCT FROM OLD.manual_override
               OR NEW.plan_type IS DISTINCT FROM OLD.plan_type
               OR NEW.paid_amount IS DISTINCT FROM OLD.paid_amount
               OR NEW.stripe_customer_id IS DISTINCT FROM OLD.stripe_customer_id
               OR NEW.stripe_subscription_id IS DISTINCT FROM OLD.stripe_subscription_id
               OR NEW.billing_date IS DISTINCT FROM OLD.billing_date
               OR NEW.card_last4 IS DISTINCT FROM OLD.card_last4
            THEN
                RAISE EXCEPTION 'Operação não permitida: campos de assinatura são gerenciados exclusivamente pelo servidor.'
                    USING ERRCODE = '42501';
            END IF;
            -- Preserva imutabilidade de id, email e created_at no update do cliente
            NEW.id := OLD.id;
            NEW.email := OLD.email;
            NEW.created_at := OLD.created_at;
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_protect_user_billing_fields
    BEFORE INSERT OR UPDATE ON public.usuarios
    FOR EACH ROW EXECUTE FUNCTION public.protect_user_billing_fields();

-- ====================================================================
-- 2. GATILHO AUTOMÁTICO DE CADASTRO (auth.users -> public.usuarios)
-- ====================================================================
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.usuarios (id, nome, email)
    VALUES (
        NEW.id,
        COALESCE(
            NULLIF(TRIM(NEW.raw_user_meta_data->>'nome'), ''),
            NULLIF(TRIM(NEW.raw_user_meta_data->>'name'), ''),
            SPLIT_PART(NEW.email, '@', 1)
        ),
        NEW.email
    )
    ON CONFLICT (id) DO UPDATE
    SET nome = EXCLUDED.nome, email = EXCLUDED.email;
    RETURN NEW;
END;
$$;

CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- ====================================================================
-- 3. TABELAS DE NEGÓCIO COM ISOLAMENTO ESTRITO POR USUÁRIO E EMPRESA
-- ====================================================================

-- A. EMPRESAS (companies)
CREATE TABLE public.companies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    cnpj TEXT NOT NULL,
    address TEXT NOT NULL,
    sector TEXT NOT NULL,
    contact TEXT DEFAULT '',
    corporate_reason TEXT DEFAULT '',
    cnae_primary TEXT DEFAULT '',
    cnae_secondary TEXT DEFAULT '',
    risk_level TEXT DEFAULT '',
    contract_status TEXT DEFAULT 'Ativo',
    creation_time BIGINT DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
    is_favorite BOOLEAN DEFAULT FALSE
);
ALTER TABLE public.companies ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.companies FORCE ROW LEVEL SECURITY;
CREATE POLICY "companies_owner_only" ON public.companies
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

-- B. COLABORADORES (collaborators)
CREATE TABLE public.collaborators (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    role TEXT NOT NULL,
    cpf TEXT NOT NULL,
    phone TEXT NOT NULL,
    admission_date TEXT NOT NULL,
    status TEXT DEFAULT 'Ativo',
    gender TEXT DEFAULT '',
    birth_date TEXT DEFAULT '',
    registration TEXT DEFAULT '',
    sector TEXT DEFAULT ''
);
ALTER TABLE public.collaborators ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.collaborators FORCE ROW LEVEL SECURITY;
CREATE POLICY "collaborators_owner_only" ON public.collaborators
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- C. OCORRÊNCIAS E ACIDENTES (occurrences)
CREATE TABLE public.occurrences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    collaborator_id UUID NOT NULL REFERENCES public.collaborators(id) ON DELETE CASCADE,
    type TEXT NOT NULL,
    description TEXT NOT NULL,
    date TEXT NOT NULL,
    time TEXT NOT NULL,
    local TEXT NOT NULL,
    severity TEXT NOT NULL,
    medical_attention BOOLEAN DEFAULT FALSE,
    days_off INTEGER DEFAULT 0,
    action_taken TEXT DEFAULT '',
    status TEXT DEFAULT 'Em análise'
);
ALTER TABLE public.occurrences ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.occurrences FORCE ROW LEVEL SECURITY;
CREATE POLICY "occurrences_owner_only" ON public.occurrences
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
        AND EXISTS (
            SELECT 1 FROM public.collaborators col
            WHERE col.id = collaborator_id AND col.user_id = auth.uid() AND col.company_id = company_id
        )
    );

-- D. TREINAMENTOS / NRs (trainings)
CREATE TABLE public.trainings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    nr TEXT NOT NULL,
    validity_months INTEGER NOT NULL,
    workload_hours INTEGER DEFAULT 8,
    is_active BOOLEAN DEFAULT TRUE
);
ALTER TABLE public.trainings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trainings FORCE ROW LEVEL SECURITY;
CREATE POLICY "trainings_owner_only" ON public.trainings
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- E. TREINAMENTOS DE COLABORADORES (collaborator_trainings)
CREATE TABLE public.collaborator_trainings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    collaborator_id UUID NOT NULL REFERENCES public.collaborators(id) ON DELETE CASCADE,
    training_id UUID NOT NULL REFERENCES public.trainings(id) ON DELETE CASCADE,
    completion_date TEXT NOT NULL,
    expiration_date TEXT NOT NULL,
    instructor TEXT DEFAULT '',
    workload_hours INTEGER DEFAULT 0,
    score TEXT DEFAULT '',
    observations TEXT DEFAULT '',
    start_date TEXT DEFAULT ''
);
ALTER TABLE public.collaborator_trainings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.collaborator_trainings FORCE ROW LEVEL SECURITY;
CREATE POLICY "collaborator_trainings_owner_only" ON public.collaborator_trainings
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
        AND EXISTS (
            SELECT 1 FROM public.collaborators col
            WHERE col.id = collaborator_id AND col.user_id = auth.uid() AND col.company_id = company_id
        )
        AND EXISTS (
            SELECT 1 FROM public.trainings t
            WHERE t.id = training_id AND t.user_id = auth.uid() AND t.company_id = company_id
        )
    );

-- F. SETORES DA EMPRESA (sectors)
CREATE TABLE public.sectors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    name TEXT NOT NULL
);
ALTER TABLE public.sectors ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sectors FORCE ROW LEVEL SECURITY;
CREATE POLICY "sectors_owner_only" ON public.sectors
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- G. CARGOS (roles)
CREATE TABLE public.roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    name TEXT NOT NULL
);
ALTER TABLE public.roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.roles FORCE ROW LEVEL SECURITY;
CREATE POLICY "roles_owner_only" ON public.roles
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- H. NORMAS SST (norms)
CREATE TABLE public.norms (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    code TEXT NOT NULL,
    description TEXT NOT NULL
);
ALTER TABLE public.norms ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.norms FORCE ROW LEVEL SECURITY;
CREATE POLICY "norms_owner_only" ON public.norms
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- I. EQUIPAMENTOS DE PROTEÇÃO INDIVIDUAL (epis)
CREATE TABLE public.epis (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    ca TEXT NOT NULL,
    manufacturer TEXT DEFAULT '',
    description TEXT DEFAULT '',
    category TEXT DEFAULT '',
    validity_months INTEGER DEFAULT 12,
    stock_quantity INTEGER DEFAULT 0
);
ALTER TABLE public.epis ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.epis FORCE ROW LEVEL SECURITY;
CREATE POLICY "epis_owner_only" ON public.epis
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- J. ENTREGAS DE EPI (epi_deliveries)
CREATE TABLE public.epi_deliveries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    collaborator_id UUID NOT NULL REFERENCES public.collaborators(id) ON DELETE CASCADE,
    epi_id UUID NOT NULL REFERENCES public.epis(id) ON DELETE CASCADE,
    delivery_date TEXT NOT NULL,
    expiration_date TEXT NOT NULL,
    quantity INTEGER DEFAULT 1,
    status TEXT DEFAULT 'Entregue',
    return_date TEXT DEFAULT '',
    receiver_signature_type TEXT DEFAULT 'Digital',
    observations TEXT DEFAULT ''
);
ALTER TABLE public.epi_deliveries ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.epi_deliveries FORCE ROW LEVEL SECURITY;
CREATE POLICY "epi_deliveries_owner_only" ON public.epi_deliveries
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
        AND EXISTS (
            SELECT 1 FROM public.collaborators col
            WHERE col.id = collaborator_id AND col.user_id = auth.uid() AND col.company_id = company_id
        )
        AND EXISTS (
            SELECT 1 FROM public.epis e
            WHERE e.id = epi_id AND e.user_id = auth.uid() AND e.company_id = company_id
        )
    );

-- K. ATESTADOS DE SAÚDE OCUPACIONAL (asos)
CREATE TABLE public.asos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    collaborator_id UUID NOT NULL REFERENCES public.collaborators(id) ON DELETE CASCADE,
    aso_type TEXT NOT NULL,
    exam_date TEXT NOT NULL,
    expiration_date TEXT NOT NULL,
    doctor_name TEXT NOT NULL,
    crm TEXT NOT NULL,
    clinic_name TEXT NOT NULL,
    aso_number TEXT DEFAULT '',
    result TEXT NOT NULL,
    restrictions TEXT DEFAULT '',
    pdf_path TEXT DEFAULT '',
    photo_path TEXT DEFAULT '',
    observations TEXT DEFAULT ''
);
ALTER TABLE public.asos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.asos FORCE ROW LEVEL SECURITY;
CREATE POLICY "asos_owner_only" ON public.asos
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
        AND EXISTS (
            SELECT 1 FROM public.collaborators col
            WHERE col.id = collaborator_id AND col.user_id = auth.uid() AND col.company_id = company_id
        )
    );

-- L. INSPEÇÕES E AUDITORIAS (inspections)
CREATE TABLE public.inspections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    inspector_name TEXT NOT NULL,
    sector TEXT NOT NULL,
    date TEXT NOT NULL,
    type TEXT NOT NULL,
    status TEXT DEFAULT 'Concluída',
    result TEXT DEFAULT 'Conforme',
    findings TEXT DEFAULT '',
    action_plan TEXT DEFAULT '',
    photo_path TEXT DEFAULT ''
);
ALTER TABLE public.inspections ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.inspections FORCE ROW LEVEL SECURITY;
CREATE POLICY "inspections_owner_only" ON public.inspections
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- M. PLANOS DE AÇÃO 5W2H (action_plans)
CREATE TABLE public.action_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES public.companies(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    description TEXT NOT NULL,
    responsible_name TEXT NOT NULL,
    priority TEXT NOT NULL,
    deadline TEXT NOT NULL,
    notes TEXT DEFAULT '',
    origin TEXT NOT NULL,
    action_type TEXT NOT NULL,
    status TEXT DEFAULT 'Identificado',
    sector TEXT DEFAULT '',
    creation_date TEXT DEFAULT '',
    tasks_json TEXT DEFAULT '[]',
    evidence_json TEXT DEFAULT '[]',
    timeline_json TEXT DEFAULT '[]'
);
ALTER TABLE public.action_plans ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.action_plans FORCE ROW LEVEL SECURITY;
CREATE POLICY "action_plans_owner_only" ON public.action_plans
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND EXISTS (
            SELECT 1 FROM public.companies c
            WHERE c.id = company_id AND c.user_id = auth.uid()
        )
    );

-- N. BIBLIOTECA SST & PLANILHAS (library_files) - Somente leitura para usuários autenticados
CREATE TABLE public.library_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    description TEXT DEFAULT '',
    link TEXT DEFAULT '',
    file_size TEXT DEFAULT '',
    file_format TEXT DEFAULT '',
    date TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    pages INTEGER DEFAULT 0,
    enabled BOOLEAN DEFAULT TRUE,
    cover_image TEXT DEFAULT '',
    category TEXT NOT NULL,
    sigla TEXT DEFAULT '',
    password TEXT DEFAULT ''
);
ALTER TABLE public.library_files ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.library_files FORCE ROW LEVEL SECURITY;
CREATE POLICY "library_files_authenticated_read" ON public.library_files
    FOR SELECT
    TO authenticated
    USING (enabled = TRUE);

-- O. INSTRUTORES E RESPONSÁVEIS TÉCNICOS (instructors)
CREATE TABLE public.instructors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    company_id UUID REFERENCES public.companies(id) ON DELETE SET NULL,
    name TEXT NOT NULL,
    document TEXT DEFAULT '',
    registration TEXT DEFAULT '',
    qualification TEXT DEFAULT '',
    phone TEXT DEFAULT '',
    email TEXT DEFAULT '',
    signature_url TEXT DEFAULT '',
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);
ALTER TABLE public.instructors ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.instructors FORCE ROW LEVEL SECURITY;
CREATE POLICY "instructors_owner_only" ON public.instructors
    FOR ALL
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id
        AND (
            company_id IS NULL
            OR EXISTS (
                SELECT 1 FROM public.companies c
                WHERE c.id = company_id AND c.user_id = auth.uid()
            )
        )
    );

-- ====================================================================
-- 4. REVOGAÇÃO GLOBAL DE PRIVILÉGIOS DO PAPEL ANÔNIMO (anon)
-- ====================================================================
REVOKE ALL ON ALL TABLES IN SCHEMA public FROM anon;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM anon;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA public FROM anon;

GRANT SELECT, INSERT, UPDATE, DELETE ON
    public.companies,
    public.collaborators,
    public.occurrences,
    public.trainings,
    public.collaborator_trainings,
    public.sectors,
    public.roles,
    public.norms,
    public.epis,
    public.epi_deliveries,
    public.asos,
    public.inspections,
    public.action_plans,
    public.instructors
TO authenticated;

REVOKE ALL ON public.library_files FROM authenticated;
GRANT SELECT ON public.library_files TO authenticated;

-- Re-sincroniza usuários já existentes em auth.users (caso já existam contas cadastradas)
INSERT INTO public.usuarios (id, nome, email)
SELECT
    u.id,
    COALESCE(
        NULLIF(TRIM(u.raw_user_meta_data->>'nome'), ''),
        NULLIF(TRIM(u.raw_user_meta_data->>'name'), ''),
        SPLIT_PART(u.email, '@', 1)
    ),
    u.email
FROM auth.users u
ON CONFLICT (id) DO NOTHING;

-- ====================================================================
-- 5. ÍNDICES PARA DESEMPENHO E FILTRAGEM RÁPIDA
-- ====================================================================
CREATE INDEX IF NOT EXISTS idx_companies_user ON public.companies(user_id);
CREATE INDEX IF NOT EXISTS idx_collaborators_user_comp ON public.collaborators(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_occurrences_user_comp ON public.occurrences(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_trainings_user_comp ON public.trainings(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_collab_trainings_user_comp ON public.collaborator_trainings(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_sectors_user_comp ON public.sectors(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_roles_user_comp ON public.roles(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_norms_user_comp ON public.norms(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_epis_user_comp ON public.epis(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_epi_deliveries_user_comp ON public.epi_deliveries(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_asos_user_comp ON public.asos(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_inspections_user_comp ON public.inspections(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_action_plans_user_comp ON public.action_plans(user_id, company_id);
CREATE INDEX IF NOT EXISTS idx_library_files_category ON public.library_files(category);
CREATE INDEX IF NOT EXISTS idx_instructors_user ON public.instructors(user_id);

-- ====================================================================
-- COMANDOS ADM (Executar apenas no SQL Editor do painel Supabase):
-- Ativar Premium manualmente:
--   UPDATE public.usuarios
--   SET manual_override = TRUE, is_premium = TRUE, is_active = TRUE,
--       plan_type = 'anual', paid_amount = 'R$ 0,00 (Cortesia ADM)'
--   WHERE email = 'cliente@empresa.com';
-- Voltar para Free:
--   UPDATE public.usuarios
--   SET manual_override = FALSE, is_premium = FALSE, is_active = FALSE
--   WHERE email = 'cliente@empresa.com';
-- ====================================================================
