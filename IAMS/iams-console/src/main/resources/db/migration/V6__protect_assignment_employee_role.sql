CREATE TRIGGER bi_assignment_employee_role
BEFORE INSERT ON assignment
FOR EACH ROW
BEGIN
    DECLARE employee_role VARCHAR(30);

    SELECT role
      INTO employee_role
      FROM app_user
     WHERE user_id = NEW.employee_id;

    IF employee_role IS NULL OR employee_role <> 'EMPLOYEE' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Assignment recipient must have EMPLOYEE role';
    END IF;
END;

CREATE TRIGGER bu_assignment_employee_role
BEFORE UPDATE ON assignment
FOR EACH ROW
BEGIN
    DECLARE employee_role VARCHAR(30);

    SELECT role
      INTO employee_role
      FROM app_user
     WHERE user_id = NEW.employee_id;

    IF employee_role IS NULL OR employee_role <> 'EMPLOYEE' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Assignment recipient must have EMPLOYEE role';
    END IF;
END;
