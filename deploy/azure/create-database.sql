-- Run once, connected to the "postgres" database as the server administrator (psql or Azure Cloud Shell).
-- The application gets its own role that owns one database and nothing else.
CREATE ROLE superlee_app LOGIN;
GRANT superlee_app TO CURRENT_USER;
CREATE DATABASE superlee OWNER superlee_app;
-- Then set the password without it appearing in a script or in the shell history:  \password superlee_app
