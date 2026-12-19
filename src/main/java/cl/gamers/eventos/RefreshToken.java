package cl.gamers.eventos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Refresh token persistido en `refresh_tokens` solo como hash SHA-256.
 * Cada emisión pertenece a una familia (`familia`) para detectar reuso y revocar toda la cadena.
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 64)
    private String jti;

    @Column(nullable = false, length = 36)
    private String familia;

    @Column(nullable = false)
    private LocalDateTime expira;

    @Column(nullable = false)
    private boolean revocado;

    @Column(nullable = false)
    private LocalDateTime creado;

    protected RefreshToken() { }

    public RefreshToken(String tokenHash, Usuario usuario, String jti, String familia, LocalDateTime expira) {
        this.tokenHash = tokenHash;
        this.usuario = usuario;
        this.jti = jti;
        this.familia = familia;
        this.expira = expira;
        this.revocado = false;
        this.creado = LocalDateTime.now();
    }

    public void revocar() { this.revocado = true; }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public Usuario getUsuario() { return usuario; }
    public String getJti() { return jti; }
    public String getFamilia() { return familia; }
    public LocalDateTime getExpira() { return expira; }
    public boolean isRevocado() { return revocado; }
    public LocalDateTime getCreado() { return creado; }
}
