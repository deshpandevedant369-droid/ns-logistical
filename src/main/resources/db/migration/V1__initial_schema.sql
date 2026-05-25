create table if not exists companies (
    id bigserial primary key,
    name varchar(255) not null,
    contact_name varchar(255) not null,
    phone varchar(255) not null,
    email varchar(255) not null,
    address varchar(1000) not null,
    gst_number varchar(255),
    bank_details varchar(1000),
    payment_details varchar(1000),
    logo_path varchar(1000),
    login_id varchar(255) unique,
    password varchar(255),
    failed_login_attempts integer not null default 0,
    locked_until timestamp,
    created_at timestamp not null,
    updated_at timestamp not null,
    version bigint
);

create table if not exists employees (
    id bigserial primary key,
    company_id bigint not null references companies(id),
    full_name varchar(255) not null,
    role varchar(255) not null,
    phone varchar(255) not null,
    email varchar(255) not null,
    active boolean not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    version bigint
);

create table if not exists trucks (
    id bigserial primary key,
    company_id bigint references companies(id),
    registration_number varchar(255) not null unique,
    capacity_tons numeric(10,2) not null,
    fuel_consumption_km_per_liter numeric(10,2),
    fuel_cost_per_liter numeric(10,2),
    status varchar(255) not null,
    insurance_expiry_date date,
    fitness_expiry_date date,
    permit_expiry_date date,
    puc_expiry_date date,
    road_tax_expiry_date date,
    created_at timestamp not null,
    updated_at timestamp not null,
    version bigint
);

create table if not exists drivers (
    id bigserial primary key,
    company_id bigint references companies(id),
    assigned_truck_id bigint references trucks(id),
    full_name varchar(255) not null,
    license_number varchar(255) not null unique,
    license_expiry_date date not null,
    phone varchar(255) not null,
    availability varchar(255) not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    version bigint
);

create table if not exists clients (
    id bigserial primary key,
    company_id bigint references companies(id),
    customer_code varchar(6) unique,
    name varchar(255) not null,
    contact_name varchar(255) not null,
    phone varchar(255) not null,
    email varchar(255) not null,
    billing_address varchar(1000) not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    version bigint
);

create table if not exists bookings (
    id bigserial primary key,
    company_id bigint references companies(id),
    client_id bigint not null references clients(id),
    truck_id bigint not null references trucks(id),
    driver_id bigint not null references drivers(id),
    origin varchar(255) not null,
    destination varchar(255) not null,
    rate numeric(12,2) not null,
    shipment_code varchar(6) unique,
    invoice_number varchar(255) unique,
    gst_percent numeric(6,2) not null default 0,
    tax_amount numeric(12,2) not null default 0,
    amount_paid numeric(12,2) not null default 0,
    payment_status varchar(255) not null default 'UNPAID',
    payment_mode varchar(255),
    due_date date,
    fuel_expense numeric(12,2) not null default 0,
    toll_expense numeric(12,2) not null default 0,
    driver_allowance numeric(12,2) not null default 0,
    loading_expense numeric(12,2) not null default 0,
    maintenance_expense numeric(12,2) not null default 0,
    miscellaneous_expense numeric(12,2) not null default 0,
    delivery_notes varchar(1000),
    receiver_name varchar(255),
    receiver_phone varchar(255),
    pod_file_name varchar(255),
    pod_uploaded_at timestamp,
    status varchar(255) not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    delivered_at timestamp,
    version bigint
);

create table if not exists auth_sessions (
    id bigserial primary key,
    company_id bigint not null references companies(id),
    token_hash varchar(64) not null unique,
    created_at timestamp not null,
    expires_at timestamp not null,
    revoked_at timestamp
);

create table if not exists app_users (
    id bigserial primary key,
    company_id bigint not null references companies(id),
    full_name varchar(255) not null,
    email varchar(255) not null,
    password varchar(255) not null,
    role varchar(255) not null,
    active boolean not null,
    failed_login_attempts integer not null default 0,
    locked_until timestamp,
    created_at timestamp not null,
    updated_at timestamp not null,
    version bigint
);

create unique index if not exists ux_app_users_company_email on app_users(company_id, email);

create table if not exists software_licenses (
    id bigserial primary key,
    license_key varchar(255) not null unique,
    company_id bigint references companies(id),
    plan varchar(255) not null,
    status varchar(255) not null,
    expires_on date not null,
    max_users integer not null,
    max_devices integer not null,
    offline_grace_days integer not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    version bigint
);

create table if not exists license_activations (
    id bigserial primary key,
    license_id bigint not null references software_licenses(id),
    device_id varchar(255) not null,
    device_name varchar(255) not null,
    activated_at timestamp not null,
    last_seen_at timestamp not null
);

create unique index if not exists ux_license_device on license_activations(license_id, device_id);

create table if not exists audit_logs (
    id bigserial primary key,
    company_id bigint references companies(id),
    action varchar(255) not null,
    method varchar(255) not null,
    path varchar(1000) not null,
    status integer not null,
    actor varchar(255) not null,
    created_at timestamp not null
);
