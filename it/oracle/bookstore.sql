-- Calls the generated bookstore client: a request with an enumeration and a collection, and a response with
-- several elements that comes back as one record (see it/oracle/mock_soap.py).
SET SERVEROUTPUT ON
WHENEVER SQLERROR EXIT FAILURE

DECLARE
    wl_lines  pk_bookstore.tp_va_order_line := pk_bookstore.tp_va_order_line();
    wl_result pk_bookstore.tp_rc_place_order_response;
    wl_book   pk_bookstore.tp_rc_book;
BEGIN
    wl_lines.EXTEND(2);
    wl_lines(1).m_isbn := '9780131103627';
    wl_lines(1).m_quantity := 1;
    wl_lines(1).m_attr_gift := TRUE;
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

    -- facets: pattern, range and length are checked before anything is sent
    wl_lines(1).m_isbn := 'not-an-isbn';
    BEGIN
        wl_result := pk_bookstore.fc_place_order('ana', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
        raise_application_error(-20999, 'expected the isbn pattern to be rejected');
    EXCEPTION
        WHEN pk_bookstore.err_input_validation THEN
            NULL;
    END;
    wl_lines(1).m_isbn := '9780131103627';
    wl_lines(1).m_quantity := 101;
    BEGIN
        wl_result := pk_bookstore.fc_place_order('ana', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
        raise_application_error(-20999, 'expected quantity 101 to be rejected');
    EXCEPTION
        WHEN pk_bookstore.err_input_validation THEN
            NULL;
    END;
    wl_lines(1).m_quantity := 1;

    -- Content-Length counts bytes: a name with a non-ASCII character must arrive intact
    wl_result := pk_bookstore.fc_place_order(UNISTR('Jos\00E9'), 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
    IF wl_result.m_order_id <> 'ORD-' || UNISTR('Jos\00E9') || '-EXPRESS' THEN
        raise_application_error(-20999, 'non-ASCII value was damaged: ' || wl_result.m_order_id);
    END IF;

    -- an HTTP error that is not a SOAP fault must not look like an empty result
    BEGIN
        wl_result := pk_bookstore.fc_place_order('unavailable', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
        raise_application_error(-20999, 'expected the 503 to be reported');
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE <> -20001 OR SQLERRM NOT LIKE '%status 503%' THEN
                raise_application_error(-20999, 'wrong error for 503: ' || SQLERRM);
            END IF;
    END;

    -- Basic authentication
    BEGIN
        wl_result := pk_bookstore.fc_place_order('needs-auth', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
        raise_application_error(-20999, 'expected 401 without credentials');
    EXCEPTION
        WHEN OTHERS THEN
            IF SQLCODE <> -20001 OR SQLERRM NOT LIKE '%status 401%' THEN
                raise_application_error(-20999, 'wrong error for 401: ' || SQLERRM);
            END IF;
    END;
    pk_bookstore.pr_set_basic_auth('svc', 's3cret');
    wl_result := pk_bookstore.fc_place_order('needs-auth', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
    pk_bookstore.pr_clear_headers;

    -- custom header
    pk_bookstore.pr_set_header('X-Api-Key', 'k-123');
    wl_result := pk_bookstore.fc_place_order('needs-key', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
    pk_bookstore.pr_clear_headers;

    -- timeout (the mock answers after 3 seconds)
    pk_bookstore.pr_set_timeout(1);
    BEGIN
        wl_result := pk_bookstore.fc_place_order('slow', 'EXPRESS', wl_lines, 'http://127.0.0.1:8080/bookstore');
        raise_application_error(-20999, 'expected a timeout');
    EXCEPTION
        WHEN OTHERS THEN
            -- UTL_HTTP reports ORA-29273 (HTTP request failed); the timeout is the cause underneath
            IF SQLCODE <> -29273 THEN
                raise_application_error(-20999, 'wrong error for the timeout: ' || SQLERRM);
            END IF;
    END;
    pk_bookstore.pr_set_timeout(60);

    -- attributes read back from a response
    wl_book := pk_bookstore.fc_get_book('9780131103627', 'http://127.0.0.1:8080/bookstore');
    IF wl_book.m_attr_id <> 'bk-7' OR wl_book.m_attr_rating <> 5 THEN
        raise_application_error(-20999, 'attributes not read: id=' || wl_book.m_attr_id || ' rating=' || wl_book.m_attr_rating);
    END IF;
    IF wl_book.m_title <> 'The C Programming Language' OR wl_book.m_author.COUNT <> 2 OR wl_book.m_author(2) <> 'Ritchie' THEN
        raise_application_error(-20999, 'elements not read');
    END IF;
    IF wl_book.m_in_stock IS NULL OR NOT wl_book.m_in_stock THEN
        raise_application_error(-20999, 'in_stock should be true');
    END IF;

    dbms_output.put_line('bookstore client: OK');
END;
/
