-- Calls the generated bookstore client: a request with an enumeration and a collection, and a response with
-- several elements that comes back as one record (see it/oracle/mock_soap.py).
SET SERVEROUTPUT ON
WHENEVER SQLERROR EXIT FAILURE

DECLARE
    wl_lines  pk_bookstore.tp_va_order_line := pk_bookstore.tp_va_order_line();
    wl_result pk_bookstore.tp_rc_place_order_response;
BEGIN
    wl_lines.EXTEND(2);
    wl_lines(1).m_isbn := '9780131103627';
    wl_lines(1).m_quantity := 1;
    wl_lines(2).m_isbn := '9780596007126';
    wl_lines(2).m_quantity := 2;

    wl_result := pk_bookstore.fc_place_order('ana', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');

    IF wl_result.m_order_id <> 'ORD-ana-EXPRESS' THEN
        raise_application_error(-20999, 'wrong order id: ' || wl_result.m_order_id);
    END IF;
    IF wl_result.m_total <> 30.5 THEN
        raise_application_error(-20999, 'wrong total: ' || wl_result.m_total);
    END IF;
    IF wl_result.m_estimated_delivery IS NULL THEN
        raise_application_error(-20999, 'estimated delivery was not read');
    END IF;

    BEGIN
        wl_result := pk_bookstore.fc_place_order('ana', 'DRONE', wl_lines, 'http://127.0.0.1:8080/bookstore');
        raise_application_error(-20999, 'expected input validation to reject DRONE');
    EXCEPTION
        WHEN pk_bookstore.err_input_validation THEN
            NULL;
    END;

    dbms_output.put_line('bookstore client: OK');
END;
/
