package ma.enset.agents.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import java.util.Locale;
import java.util.logging.Logger;

/**
 * Aspect @Log : journalise la duree d'execution de chaque methode annotee,
 * meme si elle leve une exception.
 */
@Aspect
public class JournalisationAspect {

    private static final Logger LOGGER = Logger.getLogger(JournalisationAspect.class.getName());

    @Around("execution(@ma.enset.agents.aspect.Log * *(..))")
    public Object mesurer(ProceedingJoinPoint appel) throws Throwable {
        long debut = System.nanoTime();
        try {
            return appel.proceed();
        } finally {
            double dureeMs = (System.nanoTime() - debut) / 1_000_000.0;
            LOGGER.info(String.format(Locale.ROOT, "%s executee en %.3f ms",
                    appel.getSignature().toShortString(), dureeMs));
        }
    }
}
