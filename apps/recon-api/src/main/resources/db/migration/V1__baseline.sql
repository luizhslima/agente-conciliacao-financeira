-- Esquema base da conciliação.
-- Princípios: tenant_id em toda tabela (e em toda consulta), fontes imutáveis, audit log append-only.

create extension if not exists vector;

create table tenant (
    id          uuid primary key,
    name        text        not null,
    created_at  timestamptz not null default now()
);

-- Um arquivo importado. O hash do conteúdo torna a reimportação do mesmo arquivo idempotente.
create table import_batch (
    id              uuid primary key,
    tenant_id       uuid        not null references tenant (id),
    source_type     text        not null check (source_type in ('BANK_STATEMENT', 'LEDGER', 'INVOICE')),
    source_format   text        not null check (source_format in ('CSV', 'OFX', 'CNAB240', 'NFE_XML')),
    file_name       text        not null,
    content_sha256  char(64)    not null,
    imported_at     timestamptz not null default now(),
    unique (tenant_id, source_type, content_sha256)
);

-- Crédito/débito do extrato. A chave de idempotência é o ID do banco (FITID no OFX), não os valores:
-- duas linhas com mesmo valor e data podem ser uma duplicidade real que precisa virar exceção.
create table bank_transaction (
    id                  uuid primary key,
    tenant_id           uuid           not null references tenant (id),
    batch_id            uuid           not null references import_batch (id),
    bank_account        text           not null,
    external_id         text           not null,
    booking_date        date           not null,
    amount              numeric(19, 2) not null,
    currency            char(3)        not null,
    description         text           not null,  -- dado não confiável: nunca vira instrução para o LLM
    counterparty_token  text,                     -- CPF/CNPJ tokenizado na ingestão
    created_at          timestamptz    not null default now(),
    unique (tenant_id, bank_account, external_id)
);

create index bank_transaction_tenant_date_idx on bank_transaction (tenant_id, booking_date);

-- Título a receber/pagar vindo do razão ou ERP.
create table ledger_entry (
    id                uuid primary key,
    tenant_id         uuid           not null references tenant (id),
    batch_id          uuid           not null references import_batch (id),
    document_number   text           not null,
    issue_date        date           not null,
    due_date          date           not null,
    amount            numeric(19, 2) not null,
    currency          char(3)        not null,
    fx_rate_at_issue  numeric(19, 6),
    customer_token    text,
    customer_name     text,
    created_at        timestamptz    not null default now(),
    unique (tenant_id, document_number)
);

create index ledger_entry_tenant_due_idx on ledger_entry (tenant_id, due_date);

-- Audit log imutável: propostas, decisões, versões de prompt e modelo.
create table audit_log (
    id           bigint generated always as identity primary key,
    tenant_id    uuid        not null references tenant (id),
    occurred_at  timestamptz not null default now(),
    actor        text        not null,   -- 'system', 'agent:<modelo>' ou o usuário revisor
    action       text        not null,
    entity_type  text        not null,
    entity_id    text        not null,
    payload      jsonb       not null default '{}'::jsonb
);

create index audit_log_tenant_entity_idx on audit_log (tenant_id, entity_type, entity_id);

create function audit_log_is_append_only() returns trigger
    language plpgsql as
$$
begin
    raise exception 'audit_log é append-only: % não é permitido', tg_op;
end;
$$;

create trigger audit_log_no_update_delete
    before update or delete on audit_log
    for each row execute function audit_log_is_append_only();

create trigger audit_log_no_truncate
    before truncate on audit_log
    for each statement execute function audit_log_is_append_only();
