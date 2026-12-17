package ma.enset.agents.securite;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Authentification par username / mot de passe (PBKDF2 + sel) et gestion
 * des roles de l'utilisateur courant (ThreadLocal).
 */
public final class Authentification {

    private static final ThreadLocal<Set<String>> ROLES_COURANTS = new ThreadLocal<>();
    private static final SecureRandom ALEA = new SecureRandom();
    private static final int ITERATIONS = 120_000;

    private final Map<String, Compte> comptes = new HashMap<>();

    private Authentification() {
    }

    public static Authentification creer() {
        return new Authentification();
    }

    public void ajouterCompte(String nom, char[] motDePasse, Set<String> roles) {
        Objects.requireNonNull(nom, "nom");
        if (nom.isBlank() || motDePasse == null || motDePasse.length == 0) {
            throw new IllegalArgumentException("Nom et mot de passe requis");
        }
        byte[] sel = new byte[16];
        ALEA.nextBytes(sel);
        Compte compte = new Compte(sel, empreinte(motDePasse, sel), Set.copyOf(roles));
        Arrays.fill(motDePasse, '\0');
        if (comptes.putIfAbsent(nom, compte) != null) {
            throw new IllegalArgumentException("Ce compte existe deja");
        }
    }

    /**
     * Verifie les identifiants puis execute l'operation avec les roles du
     * compte. Le contexte de securite precedent est restaure ensuite.
     */
    public void executer(String nom, char[] motDePasse, Runnable operation) {
        Compte compte = comptes.get(nom);
        boolean valide = compte != null && motDePasse != null
                && MessageDigest.isEqual(compte.empreinte(), empreinte(motDePasse, compte.sel()));
        if (motDePasse != null) {
            Arrays.fill(motDePasse, '\0');
        }
        if (!valide) {
            throw new SecurityException("Identifiants invalides");
        }

        Set<String> anciensRoles = ROLES_COURANTS.get();
        ROLES_COURANTS.set(compte.roles());
        try {
            operation.run();
        } finally {
            if (anciensRoles == null) {
                ROLES_COURANTS.remove();
            } else {
                ROLES_COURANTS.set(anciensRoles);
            }
        }
    }

    public static boolean possedeUnRole(String[] rolesAutorises) {
        Set<String> roles = ROLES_COURANTS.get();
        if (roles == null || rolesAutorises == null) {
            return false;
        }
        for (String role : rolesAutorises) {
            if (roles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    public static void deconnecter() {
        ROLES_COURANTS.remove();
    }

    private static byte[] empreinte(char[] motDePasse, byte[] sel) {
        PBEKeySpec specification = new PBEKeySpec(motDePasse, sel, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(specification).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Impossible de verifier le mot de passe", exception);
        } finally {
            specification.clearPassword();
        }
    }

    private record Compte(byte[] sel, byte[] empreinte, Set<String> roles) {
    }
}
