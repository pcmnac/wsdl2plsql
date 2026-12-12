-- Calls the generated SOAP 1.1 client against it/oracle/mock_soap.py.
SET SERVEROUTPUT ON
WHENEVER SQLERROR EXIT FAILURE

DECLARE
    wl_sum INTEGER;
BEGIN
    wl_sum := pk_calculator.fc_add(2, 3, 'http://127.0.0.1:8080/calculator');
    IF wl_sum <> 5 THEN
        raise_application_error(-20999, 'expected 5, got ' || wl_sum);
    END IF;

    wl_sum := pk_calculator.fc_add(40, 2, 'http://127.0.0.1:8080/calculator');
    IF wl_sum <> 42 THEN
        raise_application_error(-20999, 'expected 42, got ' || wl_sum);
    END IF;

    BEGIN
        wl_sum := pk_calculator.fc_add(-1, 0, 'http://127.0.0.1:8080/calculator');
        raise_application_error(-20999, 'expected a SOAP fault');
    EXCEPTION
        WHEN pk_calculator.err_soap_fault THEN
            IF pk_calculator.ex_soap_fault.m_faultstring <> 'boom' THEN
                raise_application_error(-20999, 'wrong fault string: ' || pk_calculator.ex_soap_fault.m_faultstring);
            END IF;
    END;

    dbms_output.put_line('SOAP 1.1 client: OK');
END;
/
