
package com.hacktrack.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class JuryAccountInvitation {

    private static final Logger log = LoggerFactory.getLogger(JuryAccountInvitation.class);

    private final RecoveryMail recoveryMail;

    public JuryAccountInvitation(RecoveryMail recoveryMail) {
        this.recoveryMail = recoveryMail;
    }

    public void enqueueAfterCommit(String email) {

        if (!TransactionSynchronizationManager.isSynchronizationActive()
                || !TransactionSynchronizationManager.isActualTransactionActive()) {

            throw new IllegalStateException(
                    "Jury invitation must be scheduled inside a transaction");
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        try {
                            recoveryMail.enqueue(email);
                        } catch (RuntimeException exception) {
                            log.error(
                                    "Jury account invitation could not be queued ({})",
                                    exception.getClass().getSimpleName());
                        }
                    }
                });
    }
}
