-- liquibase formatted sql
-- changeset naryndrive:001-enable-postgis
CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
