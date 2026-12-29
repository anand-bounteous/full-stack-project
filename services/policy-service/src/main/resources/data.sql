INSERT INTO policies (policy_number, holder_name, status, coverage_limit, expiry_date)
VALUES ('POL-1001', 'Asha Verma', 'ACTIVE', 50000.00, DATE '2030-12-31')
ON CONFLICT (policy_number) DO NOTHING;

INSERT INTO policies (policy_number, holder_name, status, coverage_limit, expiry_date)
VALUES ('POL-1002', 'Ravi Shankar', 'ACTIVE', 5000.00, DATE '2030-06-30')
ON CONFLICT (policy_number) DO NOTHING;

INSERT INTO policies (policy_number, holder_name, status, coverage_limit, expiry_date)
VALUES ('POL-1003', 'Meera Iyer', 'LAPSED', 75000.00, DATE '2024-01-31')
ON CONFLICT (policy_number) DO NOTHING;
