package com.calderbridge.banking.onboarding.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Application-level audit log (NOT an immutable, actor-attributed audit trail). */
@Component
public class BankAuditLogger {
    private static final Logger LOG = LoggerFactory.getLogger("BANK_AUDIT");

    public void list(String entity, int returned) { LOG.info("LIST entity={} returned={}", entity, returned); }
    public void view(String entity, String ref) { LOG.info("VIEW entity={} ref={}", entity, ref); }
    public void create(String entity, String ref) { LOG.info("CREATE entity={} ref={}", entity, ref); }
    public void update(String entity, String ref) { LOG.info("UPDATE entity={} ref={}", entity, ref); }
    public void importRun(int created, int skipped, int rejected) {
        LOG.info("IMPORT created={} skipped={} rejected={}", created, skipped, rejected);
    }
}
