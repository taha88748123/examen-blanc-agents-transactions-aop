package ma.enset.agents.aspect;

import ma.enset.agents.agent.Agent;
import ma.enset.agents.transaction.Transaction;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.DeclarePrecedence;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Aspect @Cachable : met en cache le resultat de Agent.transactionMax()
 * par agent. L'ajout d'une transaction invalide le cache avant l'execution
 * (pour qu'un observateur notifie pendant l'ajout voie la nouvelle valeur).
 *
 * La precedence place le cache avant la journalisation : un resultat servi
 * depuis le cache n'execute pas la methode et n'est donc pas journalise.
 */
@Aspect
@DeclarePrecedence("ma.enset.agents.aspect.CacheTransactionAspect, ma.enset.agents.aspect.JournalisationAspect")
public class CacheTransactionAspect {

    private final Map<Agent, Optional<Transaction>> maximums =
            Collections.synchronizedMap(new WeakHashMap<>());

    @Around(value = "execution(@ma.enset.agents.aspect.Cachable "
            + "ma.enset.agents.transaction.Transaction "
            + "ma.enset.agents.agent.Agent.transactionMax()) && this(agent)",
            argNames = "appel,agent")
    public Object lireMaximum(ProceedingJoinPoint appel, Agent agent) throws Throwable {
        Optional<Transaction> resultat = maximums.get(agent);
        if (resultat == null) {
            resultat = Optional.ofNullable((Transaction) appel.proceed());
            maximums.put(agent, resultat);
        }
        return resultat.orElse(null);
    }

    @Around(value = "execution(void ma.enset.agents.agent.Agent.ajouterTransaction("
            + "ma.enset.agents.transaction.Transaction)) && this(agent)",
            argNames = "appel,agent")
    public Object invaliderMaximum(ProceedingJoinPoint appel, Agent agent) throws Throwable {
        maximums.remove(agent);
        return appel.proceed();
    }
}
