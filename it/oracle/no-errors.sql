-- Fails when any stored unit of the schema is invalid or has compilation errors.
SET SERVEROUTPUT ON
WHENEVER SQLERROR EXIT FAILURE

DECLARE
    wl_errors INTEGER;
BEGIN
    SELECT COUNT(*) INTO wl_errors FROM user_errors WHERE attribute = 'ERROR';
    IF wl_errors > 0 THEN
        FOR r IN (SELECT name, type, line, position, text FROM user_errors WHERE attribute = 'ERROR' ORDER BY name, type, sequence) LOOP
            dbms_output.put_line(r.type || ' ' || r.name || ' ' || r.line || ':' || r.position || ' ' || r.text);
        END LOOP;
        raise_application_error(-20998, wl_errors || ' compilation error(s)');
    END IF;
    dbms_output.put_line('no compilation errors');
END;
/
