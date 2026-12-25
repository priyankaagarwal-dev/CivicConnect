-- Seed canonical municipal departments for automatic complaint category routing

INSERT INTO departments (name, slug, description, created_at, updated_at) VALUES
    ('Roads & Works', 'roads', 'Handles potholes, damaged roads, and pavement repairs.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Solid Waste Management', 'garbage', 'Handles garbage accumulation, overflowing bins, and waste collection.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Water Supply', 'water', 'Handles water leaks, supply disruptions, and pipeline issues.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Drainage & Stormwater', 'drainage', 'Handles blocked drains, waterlogging, and stormwater infrastructure.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Electricity & Street Lighting', 'lighting', 'Handles faulty or unlit streetlights and public lighting poles.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Public Sanitation', 'sanitation', 'Handles public hygiene, sanitation facilities, and cleanliness drives.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('General Administration', 'general', 'Handles miscellaneous civic issues not covered by specialized departments.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
