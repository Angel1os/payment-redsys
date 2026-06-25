package ecdc.payment.external;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RedsysSignatureUtilTest {

    @Test
    void createsOfficialRedsysHmacSha512V2SampleSignature() {
        String merchantParameters = "eyJEU19NRVJDSEFOVF9PUkRFUiI6IjAwMDE0MzM4ejc0NCIsIkRTX01FUkNIQU5UX01FUkNIQU5UQ09ERSI6Ijk5OTAwODg4MSIsIkRTX01FUkNIQU5UX1RFUk1JTkFMIjoiMDAxIiwiRFNfTUVSQ0hBTlRfQ1VSUkVOQ1kiOiI5NzgiLCJEU19NRVJDSEFOVF9UUkFOU0FDVElPTlRZUEUiOiIwIiwiRFNfTUVSQ0hBTlRfQU1PVU5UIjoiMjQ5IiwiRFNfTUVSQ0hBTlRfTUVSQ0hBTlRVUkwiOiJodHRwOi8vd3d3LnBydWViYS5jb20vdXJsTm90aWZpY2FjaW9uLnBocCIsIkRTX01FUkNIQU5UX1VSTE9LIjoiaHR0cDovL3d3dy5wcnVlYmEuY29tL3VybE9LLnBocCIsIkRTX01FUkNIQU5UX1VSTEtPIjoiaHR0cDovL3d3dy5wcnVlYmEuY29tL3VybEtPLnBocCJ9";
        String expectedSignature = "DfXW23aJNwzzLH2IoV5c9YiRKOf4cUgTbd4XtDIxDM_P-XEr79S3cQy_GZUl6P2Sf-udXwRGI0_NoLJ3ChIJkg";

        String actualSignature = RedsysSignatureUtil.createMerchantSignature(
                "00014338z744",
                merchantParameters,
                "sq7HjrUOBfKmC576ILgskD5srU870gJ7"
        );

        assertEquals(expectedSignature, actualSignature);
    }
}
