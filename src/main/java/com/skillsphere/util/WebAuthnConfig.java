
package com.skillsphere.util;

import com.skillsphere.dao.AdminPasskeyCredentialRepository;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.data.RelyingPartyIdentity;

public final class WebAuthnConfig {

    private static final String RP_ID = "localhost";
    private static final String RP_NAME = "SkillSphere";
    private static final String ORIGIN = "http://localhost:8080";

    private static final RelyingParty RELYING_PARTY =
        RelyingParty.builder()
            .identity(
                RelyingPartyIdentity.builder()
                    .id(RP_ID)
                    .name(RP_NAME)
                    .build()
            )
            .credentialRepository(
                new AdminPasskeyCredentialRepository()
            )
            .origins(java.util.Collections.singleton(ORIGIN))
            .allowOriginPort(false)
            .allowOriginSubdomain(false)
            .build();

    private WebAuthnConfig() {
        // Utility class
    }

    public static RelyingParty getRelyingParty() {
        return RELYING_PARTY;
    }
}
