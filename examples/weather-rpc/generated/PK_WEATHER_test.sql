SET SERVEROUTPUT ON;

BEGIN

    -- test skeleton for: fc_get_temperature
    DECLARE

        wl_result NUMBER;
        wl_city CLOB;
        wl_on TIMESTAMP WITH TIME ZONE;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_city := 'abcdef';

        wl_on := TO_TIMESTAMP_TZ('2014-01-01', 'YYYY-MM-DDTZH:TZM');

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_get_temperature()');
        t := dbms_utility.get_time();
        wl_result := pk_weather.fc_get_temperature(wl_city, wl_on);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result: ' || (TRIM(TO_CHAR(wl_result, '9999999999.99'))));

    EXCEPTION

        WHEN pk_weather.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_faultcode: ' || (dbms_xmlgen.convert(pk_weather.ex_soap_fault.m_faultcode, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultstring: ' || (dbms_xmlgen.convert(pk_weather.ex_soap_fault.m_faultstring, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultactor: ' || (dbms_xmlgen.convert(pk_weather.ex_soap_fault.m_faultactor, dbms_xmlgen.entity_encode)));

        WHEN pk_weather.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

    -- test skeleton for: fc_is_raining
    DECLARE

        wl_result BOOLEAN;
        wl_city CLOB;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_city := 'abcdef';

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_is_raining()');
        t := dbms_utility.get_time();
        wl_result := pk_weather.fc_is_raining(wl_city);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result: ' || (CASE wl_result WHEN true THEN 'true' ELSE 'false' END));

    EXCEPTION

        WHEN pk_weather.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_faultcode: ' || (dbms_xmlgen.convert(pk_weather.ex_soap_fault.m_faultcode, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultstring: ' || (dbms_xmlgen.convert(pk_weather.ex_soap_fault.m_faultstring, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_faultactor: ' || (dbms_xmlgen.convert(pk_weather.ex_soap_fault.m_faultactor, dbms_xmlgen.entity_encode)));

        WHEN pk_weather.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

END;
/

