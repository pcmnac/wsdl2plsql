SET SERVEROUTPUT ON;

BEGIN

    -- test skeleton for: fc_get_book
    DECLARE

        wl_result pk_bookstore.tp_rc_book;
        wl_isbn CLOB;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_isbn := 'abcdef';

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_get_book()');
        t := dbms_utility.get_time();
        wl_result := pk_bookstore.fc_get_book(wl_isbn);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result:');
        dbms_output.put_line('    m_isbn: ' || (dbms_xmlgen.convert(wl_result.m_isbn, dbms_xmlgen.entity_encode)));
        dbms_output.put_line('    m_title: ' || (dbms_xmlgen.convert(wl_result.m_title, dbms_xmlgen.entity_encode)));
        dbms_output.put_line('    m_author <<varray[' || wl_result.m_author.COUNT || ']>>:');
        FOR i2 IN 1..wl_result.m_author.COUNT LOOP

            dbms_output.put_line('        m_author(' || i2 || '): ' || (dbms_xmlgen.convert(wl_result.m_author(i2), dbms_xmlgen.entity_encode)));

        END LOOP;
        dbms_output.put_line('    m_price: ' || (TRIM(TO_CHAR(wl_result.m_price, '9999999999.99'))));
        dbms_output.put_line('    m_published: ' || (TO_CHAR(wl_result.m_published, 'YYYY-MM-DD')));
        dbms_output.put_line('    m_in_stock: ' || (CASE wl_result.m_in_stock WHEN true THEN 'true' ELSE 'false' END));
        dbms_output.put_line('    m_cover: ' || '<<BASE64 BINARY DATA (' || length(wl_result.m_cover) || ' bytes)>>');
        dbms_output.put_line('    m_attr_id: ' || (dbms_xmlgen.convert(wl_result.m_attr_id, dbms_xmlgen.entity_encode)));
        dbms_output.put_line('    m_attr_rating: ' || wl_result.m_attr_rating);

    EXCEPTION

        WHEN pk_bookstore.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_faultcode: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultcode, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultstring: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultstring, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultactor: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultactor, dbms_xmlgen.entity_encode)));

        WHEN pk_bookstore.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

    -- test skeleton for: fc_search_books
    DECLARE

        wl_result pk_bookstore.tp_va_book;
        wl_query CLOB;
        wl_max_results INTEGER;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_query := 'abcdef';

        wl_max_results := 1234567890;

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_search_books()');
        t := dbms_utility.get_time();
        wl_result := pk_bookstore.fc_search_books(wl_query, wl_max_results);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result <<varray[' || wl_result.COUNT || ']>>:');
        FOR i2 IN 1..wl_result.COUNT LOOP

            dbms_output.put_line('    wl_result(' || i2 || '):');
            dbms_output.put_line('        m_isbn: ' || (dbms_xmlgen.convert(wl_result(i2).m_isbn, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('        m_title: ' || (dbms_xmlgen.convert(wl_result(i2).m_title, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('        m_author <<varray[' || wl_result(i2).m_author.COUNT || ']>>:');
            FOR i3 IN 1..wl_result(i2).m_author.COUNT LOOP

                dbms_output.put_line('            m_author(' || i3 || '): ' || (dbms_xmlgen.convert(wl_result(i2).m_author(i3), dbms_xmlgen.entity_encode)));

            END LOOP;
            dbms_output.put_line('        m_price: ' || (TRIM(TO_CHAR(wl_result(i2).m_price, '9999999999.99'))));
            dbms_output.put_line('        m_published: ' || (TO_CHAR(wl_result(i2).m_published, 'YYYY-MM-DD')));
            dbms_output.put_line('        m_in_stock: ' || (CASE wl_result(i2).m_in_stock WHEN true THEN 'true' ELSE 'false' END));
            dbms_output.put_line('        m_cover: ' || '<<BASE64 BINARY DATA (' || length(wl_result(i2).m_cover) || ' bytes)>>');
            dbms_output.put_line('        m_attr_id: ' || (dbms_xmlgen.convert(wl_result(i2).m_attr_id, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('        m_attr_rating: ' || wl_result(i2).m_attr_rating);

        END LOOP;

    EXCEPTION

        WHEN pk_bookstore.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_faultcode: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultcode, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultstring: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultstring, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultactor: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultactor, dbms_xmlgen.entity_encode)));

        WHEN pk_bookstore.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

    -- test skeleton for: fc_place_order
    DECLARE

        wl_result pk_bookstore.tp_rc_place_order_response;
        wl_customer CLOB;
        wl_shipping CLOB;
        wl_line pk_bookstore.tp_va_order_line;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_customer := 'abcdef';

        wl_shipping := 'STANDARD';

        wl_line := pk_bookstore.tp_va_order_line();

        FOR i2 IN 1..3 LOOP

            wl_line.EXTEND(1);
            wl_line(i2).m_isbn := 'abcdef';
            wl_line(i2).m_quantity := 1234567890;
            wl_line(i2).m_attr_gift := true;

        END LOOP;

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_place_order()');
        t := dbms_utility.get_time();
        wl_result := pk_bookstore.fc_place_order(wl_customer, wl_shipping, wl_line);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result:');
        dbms_output.put_line('    m_order_id: ' || (dbms_xmlgen.convert(wl_result.m_order_id, dbms_xmlgen.entity_encode)));
        dbms_output.put_line('    m_total: ' || (TRIM(TO_CHAR(wl_result.m_total, '9999999999.99'))));
        dbms_output.put_line('    m_estimated_delivery: ' || (TO_CHAR(wl_result.m_estimated_delivery, 'YYYY-MM-DD')));

    EXCEPTION

        WHEN pk_bookstore.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_faultcode: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultcode, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultstring: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultstring, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultactor: ' || (dbms_xmlgen.convert(pk_bookstore.ex_soap_fault.m_faultactor, dbms_xmlgen.entity_encode)));

        WHEN pk_bookstore.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

END;
/

