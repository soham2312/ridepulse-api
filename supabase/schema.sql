-- RidePulse Initial Supabase PostgreSQL Schema

create extension if not exists "pgcrypto";

-- 1. Rider profiles (linked 1:1 to Supabase auth.users)
create table if not exists public.riders (
    id uuid primary key references auth.users(id) on delete cascade,
    username text unique not null,
    full_name text,
    avatar_url text,
    bike_model text,
    ride_preferences text[] default '{}',
    created_at timestamptz not null default now()
);

create index if not exists idx_riders_preferences
    on public.riders using gin (ride_preferences);

-- 2. Rides posted by riders
create table if not exists public.rides (
    id uuid primary key default gen_random_uuid(),
    creator_id uuid not null references public.riders(id) on delete cascade,
    title text not null,
    description text,
    ride_style text not null default 'chill',
    start_time timestamptz not null,
    start_lat double precision not null,
    start_lng double precision not null,
    end_lat double precision not null,
    end_lng double precision not null,
    route_polyline text,
    max_riders integer,
    status text not null default 'planned' check (status in ('planned', 'active', 'completed', 'cancelled')),
    created_at timestamptz not null default now()
);

create index if not exists idx_rides_status_start_time
    on public.rides (status, start_time);

-- 3. Ride participants (join/leave a ride)
create table if not exists public.ride_participants (
    id uuid primary key default gen_random_uuid(),
    ride_id uuid not null references public.rides(id) on delete cascade,
    rider_id uuid not null references public.riders(id) on delete cascade,
    role text not null default 'rider' check (role in ('host', 'rider')),
    status text not null default 'joined' check (status in ('joined', 'left')),
    joined_at timestamptz not null default now(),
    unique (ride_id, rider_id)
);

-- 4. Planned stops along a ride
create table if not exists public.ride_stops (
    id uuid primary key default gen_random_uuid(),
    ride_id uuid not null references public.rides(id) on delete cascade,
    name text not null,
    stop_type text not null default 'meetup' check (stop_type in ('meetup', 'fuel', 'food', 'viewpoint', 'destination')),
    lat double precision not null,
    lng double precision not null,
    order_index integer not null,
    planned_arrival timestamptz
);

create index if not exists idx_ride_stops_ride_order
    on public.ride_stops (ride_id, order_index);

-- 5. Live rider location polling (upserted per rider per active ride)
create table if not exists public.rider_locations (
    ride_id uuid not null references public.rides(id) on delete cascade,
    rider_id uuid not null references public.riders(id) on delete cascade,
    lat double precision not null,
    lng double precision not null,
    heading real,
    speed real,
    updated_at timestamptz not null default now(),
    primary key (ride_id, rider_id)
);

-- 6. Friends (matched on ride preferences)
create table if not exists public.friendships (
    id uuid primary key default gen_random_uuid(),
    requester_id uuid not null references public.riders(id) on delete cascade,
    addressee_id uuid not null references public.riders(id) on delete cascade,
    status text not null default 'pending' check (status in ('pending', 'accepted', 'blocked')),
    created_at timestamptz not null default now(),
    unique (requester_id, addressee_id),
    check (requester_id <> addressee_id)
);
