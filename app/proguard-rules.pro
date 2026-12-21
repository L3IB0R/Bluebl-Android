# BlueBl — reglas de ProGuard/R8 para el build de release

# BouncyCastle: proveedor JCE registrado por reflexión (Ed25519 / X25519)
-keep class org.bouncycastle.jce.provider.BouncyCastleProvider { *; }
-keep class org.bouncycastle.crypto.** { *; }
-keep class org.bouncycastle.math.** { *; }
-keep class org.bouncycastle.asn1.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn javax.naming.**

# Las clases del protocolo se serializan/reflejan por nombre de campo
-keep class com.l3ib0r.bluebl.proto.** { *; }
-keep class com.l3ib0r.bluebl.crypto.** { *; }
-keep class com.l3ib0r.bluebl.data.** { *; }

# Servicio en primer plano instanciado por el sistema
-keep class com.l3ib0r.bluebl.net.MeshNodeService { *; }
