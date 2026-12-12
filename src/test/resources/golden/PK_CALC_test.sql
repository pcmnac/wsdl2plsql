SET SERVEROUTPUT ON;

BEGIN

    -- test skeleton for: fc_ws_add_request_type
    DECLARE

        wl_result INTEGER;
        wl_int1 INTEGER;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_int1 := 1234567890;

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_ws_add_request_type()');
        t := dbms_utility.get_time();
        wl_result := pk_calc.fc_ws_add_request_type(wl_int1);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result: ' || wl_result);

    EXCEPTION

        WHEN pk_calc.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_faultcode: ' || (dbms_xmlgen.convert(pk_calc.ex_soap_fault.m_faultcode, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultstring: ' || (dbms_xmlgen.convert(pk_calc.ex_soap_fault.m_faultstring, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultactor: ' || (dbms_xmlgen.convert(pk_calc.ex_soap_fault.m_faultactor, dbms_xmlgen.entity_encode)));

        WHEN pk_calc.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

END;
/

