# FrostHome — regras do R8 (otimização da versão release)

# O código da própria launcher fica inteiro (serviços, widgets, reflexão e Binder do feed).
# As bibliotecas (Compose, Kotlin, AndroidX) continuam sendo encolhidas e otimizadas.
-keep class com.igor.frosthome.** { *; }

# Mantém nomes de arquivo/linha nos erros salvos (relatório de erros legível)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# APIs ocultas do sistema usadas por reflexão (expandir notificações/configurações rápidas)
-dontwarn android.app.StatusBarManager
