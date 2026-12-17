package ma.enset.agents.aspect;

import ma.enset.agents.securite.Authentification;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.DeclarePrecedence;

/**
 * Aspect @SecuredBy : verifie avant l'appel que l'utilisateur authentifie
 * possede au moins un des roles requis.
 */
@Aspect
@DeclarePrecedence("ma.enset.agents.aspect.SecuriteAspect, *")
public class SecuriteAspect {

    @Before(value = "execution(* *(..)) && @annotation(regle)", argNames = "regle")
    public void verifierDroits(SecuredBy regle) {
        if (!Authentification.possedeUnRole(regle.roles())) {
            throw new SecurityException("Acces refuse : role requis " + String.join("/", regle.roles()));
        }
    }
}
