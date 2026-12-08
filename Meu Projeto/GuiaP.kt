plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.moradanova.leitegestao"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.moradanova.leitegestao"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
}

package com.moradanova.leitegestao

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ============================================================================
// 1. MODELOS DE DADOS (12 QUADROS DO GUIA PRÁTICO - TCC MORADA NOVA-CE)
// ============================================================================

// Quadro 1: Identificação e Caracterização da Propriedade
data class PropriedadeInfo(
    val nomeResponsavel: String = "Antônio Carlos da Silva",
    val localizacao: String = "Morada Nova - CE",
    val tempoAtividade: String = "18 anos",
    val vacasLactacao: Int = 14,
    val outrasAtividades: String = "Ovinos, galinhas, palma forrageira e mandioca",
    val fontesAlimentacao: String = "Capim-elefante, silagem de sorgo, palma e ração",
    val fonteAgua: String = "Poço artesiano (bomba submersa) e açude",
    val pessoasEnvolvidas: String = "Produtor, esposa e filhos (gestão familiar)",
    val principaisDificuldades: String = "Custo da ração na seca e manutenção da bomba do poço"
)

// Quadro 2: Controle Diário da Produção de Leite
data class RegistroProducao(
    val id: Long,
    val data: String,
    val manhaLitros: Double,
    val tardeLitros: Double,
    val observacao: String
) {
    val totalLitros: Double get() = manhaLitros + tardeLitros
}

// Quadro 3: Controle Mensal de Receitas
data class RegistroReceita(
    val id: Long,
    val data: String,
    val descricao: String,
    val litrosVendidos: Double,
    val valorRecebido: Double
)

// Quadro 4: Controle Mensal de Despesas
enum class CategoriaDespesa(val titulo: String) {
    ALIMENTACAO("Alimentação"),
    SANIDADE("Sanidade"),
    OPERACIONAL("Operacional"),
    MANUTENCAO("Manutenção"),
    OUTRAS("Outras")
}

data class RegistroDespesa(
    val id: Long,
    val data: String,
    val descricao: String,
    val categoria: CategoriaDespesa,
    val valor: Double
)

// Quadro 5: Levantamento dos Custos da Atividade Leiteira
data class CustosProducaoMensal(
    val racaoConcentrados: Double = 3450.0,
    val alimentosVolumosos: Double = 850.0,
    val salMineral: Double = 480.0,
    val medicamentosVacinas: Double = 390.0,
    val assistenciaVeterinaria: Double = 200.0,
    val energiaEletrica: Double = 620.0,
    val combustivelMaquinas: Double = 410.0,
    val manutencaoEquipamentos: Double = 280.0,
    val outrosCustos: Double = 195.0
) {
    val totalGeral: Double
        get() = racaoConcentrados + alimentosVolumosos + salMineral +
                medicamentosVacinas + assistenciaVeterinaria + energiaEletrica +
                combustivelMaquinas + manutencaoEquipamentos + outrosCustos

    val totalAlimentacao: Double
        get() = racaoConcentrados + alimentosVolumosos + salMineral
}

// Quadro 6: Planejamento da Alimentação do Rebanho
data class PlanejamentoAlimentar(
    val id: String,
    val periodo: String,
    val alimentosDisponiveis: String,
    val necessidades: String,
    val providencias: String
)

// Quadro 7: Acompanhamento da Disponibilidade de Água
data class RegistroAgua(
    val id: Long,
    val data: String,
    val fonte: String,
    val condicao: String, // "Normal", "Alerta", "Crítico"
    val problema: String,
    val providencia: String
)

// Quadro 8: Calendário de Acompanhamento Sanitário
data class RegistroSanitario(
    val id: Long,
    val grupoAnimal: String,
    val procedimento: String,
    val dataRealizada: String,
    val proximaData: String,
    val responsavel: String
)

// Quadro 9: Planejamento de Metas da Propriedade
data class MetaPropriedade(
    val id: Long,
    val objetivo: String,
    val prazo: String,
    val recursos: String,
    val acoes: String,
    val situacao: String // "A iniciar", "Em andamento", "Concluída"
)

// Quadro 10: Planejamento de Investimentos
data class InvestimentoPlanejado(
    val id: Long,
    val investimento: String,
    val necessidade: String,
    val custoEstimado: Double,
    val prioridade: String, // "Alta", "Média", "Baixa"
    val prazo: String
)

// Quadro 11: Organização Semanal das Atividades
data class TarefaSemanal(
    val id: Long,
    val atividade: String,
    val responsavel: String,
    val frequencia: String,
    val periodo: String,
    val concluida: Boolean
)

// Quadro 12: Avaliação Mensal do Planejamento
data class AvaliacaoMensalItem(
    val id: String,
    val aspecto: String,
    val resultado: String,
    val dificuldade: String,
    val acaoNecessaria: String
)

object FormatUtils {
    private val localeBR = Locale("pt", "BR")
    fun moeda(valor: Double): String = String.format(localeBR, "R$ %.2f", valor)
    fun litros(valor: Double): String = String.format(localeBR, "%.1f L", valor)
    fun dataHoje(): String = SimpleDateFormat("dd/MM/yyyy", localeBR).format(Date())
}

// ============================================================================
// 2. VIEWMODEL COM PERSISTÊNCIA LOCAL OFFLINE (SHAREDPREFERENCES + JSON)
// ============================================================================

class LeiteGestaoViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("leite_gestao_morada_nova", Context.MODE_PRIVATE)

    var propriedade by mutableStateOf(PropriedadeInfo())
        private set

    var producoes by mutableStateOf<List<RegistroProducao>>(emptyList())
        private set

    var receitas by mutableStateOf<List<RegistroReceita>>(emptyList())
        private set

    var despesas by mutableStateOf<List<RegistroDespesa>>(emptyList())
        private set

    var custosMensais by mutableStateOf(CustosProducaoMensal())
        private set

    var planoAlimentar by mutableStateOf<List<PlanejamentoAlimentar>>(emptyList())
        private set

    var registrosAgua by mutableStateOf<List<RegistroAgua>>(emptyList())
        private set

    var calendarioSanitario by mutableStateOf<List<RegistroSanitario>>(emptyList())
        private set

    var metas by mutableStateOf<List<MetaPropriedade>>(emptyList())
        private set

    var investimentos by mutableStateOf<List<InvestimentoPlanejado>>(emptyList())
        private set

    var rotinaSemanal by mutableStateOf<List<TarefaSemanal>>(emptyList())
        private set

    var avaliacaoMensal by mutableStateOf<List<AvaliacaoMensalItem>>(emptyList())
        private set

    init {
        carregarDados()
    }

    // --- INDICADORES CALCULADOS ---
    val mediaDiariaLitros: Double
        get() = if (producoes.isEmpty()) 0.0 else producoes.sumOf { it.totalLitros } / producoes.size

    val mediaPorVaca: Double
        get() = mediaDiariaLitros / propriedade.vacasLactacao.coerceAtLeast(1)

    val totalReceitas: Double
        get() = receitas.sumOf { it.valorRecebido }

    val totalDespesas: Double
        get() = despesas.sumOf { it.valor }

    val saldoCaixa: Double
        get() = totalReceitas - totalDespesas

    val litrosVendidosMes: Double
        get() = receitas.sumOf { it.litrosVendidos }

    val custoPorLitro: Double
        get() {
            val baseLitros = if (litrosVendidosMes > 0) litrosVendidosMes else (mediaDiariaLitros * 30.0)
            return if (baseLitros > 0) custosMensais.totalGeral / baseLitros else 0.0
        }

    // --- AÇÕES DE ATUALIZAÇÃO ---
    fun salvarPropriedade(nova: PropriedadeInfo) {
        propriedade = nova
        persistirTudo()
    }

    fun adicionarProducao(data: String, manha: Double, tarde: Double, obs: String) {
        if (manha <= 0 && tarde <= 0) return
        producoes = listOf(
            RegistroProducao(System.currentTimeMillis(), data.ifBlank { FormatUtils.dataHoje() }, manha, tarde, obs)
        ) + producoes
        persistirTudo()
    }

    fun removerProducao(id: Long) {
        producoes = producoes.filterNot { it.id == id }
        persistirTudo()
    }

    fun adicionarReceita(data: String, desc: String, litros: Double, valor: Double) {
        if (valor <= 0) return
        receitas = listOf(
            RegistroReceita(System.currentTimeMillis(), data.ifBlank { FormatUtils.dataHoje() }, desc.ifBlank { "Venda de leite" }, litros, valor)
        ) + receitas
        persistirTudo()
    }

    fun adicionarDespesa(data: String, desc: String, cat: CategoriaDespesa, valor: Double) {
        if (desc.isBlank() || valor <= 0) return
        despesas = listOf(
            RegistroDespesa(System.currentTimeMillis(), data.ifBlank { FormatUtils.dataHoje() }, desc, cat, valor)
        ) + despesas
        persistirTudo()
    }

    fun atualizarCustosMensais(novos: CustosProducaoMensal) {
        custosMensais = novos
        persistirTudo()
    }

    fun adicionarRegistroAgua(fonte: String, condicao: String, problema: String, providencia: String) {
        if (fonte.isBlank()) return
        registrosAgua = listOf(
            RegistroAgua(System.currentTimeMillis(), FormatUtils.dataHoje(), fonte, condicao, problema, providencia)
        ) + registrosAgua
        persistirTudo()
    }

    fun adicionarSanitario(grupo: String, proc: String, data: String, prox: String, resp: String) {
        if (proc.isBlank()) return
        calendarioSanitario = listOf(
            RegistroSanitario(System.currentTimeMillis(), grupo.ifBlank { "Rebanho Geral" }, proc, data, prox, resp)
        ) + calendarioSanitario
        persistirTudo()
    }

    fun adicionarMeta(objetivo: String, prazo: String, recursos: String, acoes: String) {
        if (objetivo.isBlank()) return
        metas = listOf(
            MetaPropriedade(System.currentTimeMillis(), objetivo, prazo, recursos, acoes, "A iniciar")
        ) + metas
        persistirTudo()
    }

    fun avancarStatusMeta(id: Long) {
        metas = metas.map {
            if (it.id == id) {
                val prox = when (it.situacao) {
                    "A iniciar" -> "Em andamento"
                    "Em andamento" -> "Concluída"
                    else -> "A iniciar"
                }
                it.copy(situacao = prox)
            } else it
        }
        persistirTudo()
    }

    fun adicionarInvestimento(nome: String, necessidade: String, custo: Double, prioridade: String, prazo: String) {
        if (nome.isBlank()) return
        investimentos = listOf(
            InvestimentoPlanejado(System.currentTimeMillis(), nome, necessidade, custo, prioridade, prazo)
        ) + investimentos
        persistirTudo()
    }

    fun alternarTarefaSemanal(id: Long) {
        rotinaSemanal = rotinaSemanal.map {
            if (it.id == id) it.copy(concluida = !it.concluida) else it
        }
        persistirTudo()
    }

    fun restaurarExemploTCC() {
        carregarDadosPadrao()
        persistirTudo()
    }

    // --- PERSISTÊNCIA JSON ---
    private fun persistirTudo() {
        val root = JSONObject().apply {
            put("prop", JSONObject().apply {
                put("nome", propriedade.nomeResponsavel)
                put("loc", propriedade.localizacao)
                put("tempo", propriedade.tempoAtividade)
                put("vacas", propriedade.vacasLactacao)
                put("outras", propriedade.outrasAtividades)
                put("alim", propriedade.fontesAlimentacao)
                put("agua", propriedade.fonteAgua)
                put("pessoas", propriedade.pessoasEnvolvidas)
                put("dif", propriedade.principaisDificuldades)
            })
            put("producoes", JSONArray().apply {
                producoes.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("data", it.data)
                        put("m", it.manhaLitros); put("t", it.tardeLitros); put("obs", it.observacao)
                    })
                }
            })
            put("receitas", JSONArray().apply {
                receitas.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("data", it.data); put("desc", it.descricao)
                        put("litros", it.litrosVendidos); put("val", it.valorRecebido)
                    })
                }
            })
            put("despesas", JSONArray().apply {
                despesas.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("data", it.data); put("desc", it.descricao)
                        put("cat", it.categoria.name); put("val", it.valor)
                    })
                }
            })
            put("custos", JSONObject().apply {
                put("racao", custosMensais.racaoConcentrados)
                put("volumoso", custosMensais.alimentosVolumosos)
                put("sal", custosMensais.salMineral)
                put("med", custosMensais.medicamentosVacinas)
                put("vet", custosMensais.assistenciaVeterinaria)
                put("energia", custosMensais.energiaEletrica)
                put("comb", custosMensais.combustivelMaquinas)
                put("manut", custosMensais.manutencaoEquipamentos)
                put("outros", custosMensais.outrosCustos)
            })
            put("agua", JSONArray().apply {
                registrosAgua.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("data", it.data); put("fonte", it.fonte)
                        put("cond", it.condicao); put("prob", it.problema); put("prov", it.providencia)
                    })
                }
            })
            put("sanitario", JSONArray().apply {
                calendarioSanitario.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("grupo", it.grupo); put("proc", it.procedimento)
                        put("data", it.dataRealizada); put("prox", it.proximaData); put("resp", it.responsavel)
                    })
                }
            })
            put("metas", JSONArray().apply {
                metas.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("obj", it.objetivo); put("prazo", it.prazo)
                        put("rec", it.recursos); put("acoes", it.acoes); put("sit", it.situacao)
                    })
                }
            })
            put("investimentos", JSONArray().apply {
                investimentos.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("inv", it.investimento); put("nec", it.necessidade)
                        put("custo", it.custoEstimado); put("prio", it.prioridade); put("prazo", it.prazo)
                    })
                }
            })
            put("rotina", JSONArray().apply {
                rotinaSemanal.forEach {
                    put(JSONObject().apply {
                        put("id", it.id); put("ativ", it.atividade); put("resp", it.responsavel)
                        put("freq", it.frequencia); put("per", it.periodo); put("done", it.concluida)
                    })
                }
            })
        }
        prefs.edit().putString("dados_json", root.toString()).apply()
    }

    private fun carregarDados() {
        val raw = prefs.getString("dados_json", null)
        if (raw == null) {
            carregarDadosPadrao()
            persistirTudo()
            return
        }
        try {
            val root = JSONObject(raw)
            root.optJSONObject("prop")?.let { p ->
                propriedade = PropriedadeInfo(
                    nomeResponsavel = p.optString("nome", propriedade.nomeResponsavel),
                    localizacao = p.optString("loc", propriedade.localizacao),
                    tempoAtividade = p.optString("tempo", propriedade.tempoAtividade),
                    vacasLactacao = p.optInt("vacas", 14),
                    outrasAtividades = p.optString("outras", propriedade.outrasAtividades),
                    fontesAlimentacao = p.optString("alim", propriedade.fontesAlimentacao),
                    fonteAgua = p.optString("agua", propriedade.fonteAgua),
                    pessoasEnvolvidas = p.optString("pessoas", propriedade.pessoasEnvolvidas),
                    principaisDificuldades = p.optString("dif", propriedade.principaisDificuldades)
                )
            }
            root.optJSONArray("producoes")?.let { arr ->
                producoes = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RegistroProducao(o.getLong("id"), o.getString("data"), o.getDouble("m"), o.getDouble("t"), o.optString("obs"))
                }
            }
            root.optJSONArray("receitas")?.let { arr ->
                receitas = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RegistroReceita(o.getLong("id"), o.getString("data"), o.getString("desc"), o.getDouble("litros"), o.getDouble("val"))
                }
            }
            root.optJSONArray("despesas")?.let { arr ->
                despesas = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val cat = runCatching { CategoriaDespesa.valueOf(o.getString("cat")) }.getOrDefault(CategoriaDespesa.OUTRAS)
                    RegistroDespesa(o.getLong("id"), o.getString("data"), o.getString("desc"), cat, o.getDouble("val"))
                }
            }
            root.optJSONObject("custos")?.let { c ->
                custosMensais = CustosProducaoMensal(
                    racaoConcentrados = c.optDouble("racao"),
                    alimentosVolumosos = c.optDouble("volumoso"),
                    salMineral = c.optDouble("sal"),
                    medicamentosVacinas = c.optDouble("med"),
                    assistenciaVeterinaria = c.optDouble("vet"),
                    energiaEletrica = c.optDouble("energia"),
                    combustivelMaquinas = c.optDouble("comb"),
                    manutencaoEquipamentos = c.optDouble("manut"),
                    outrosCustos = c.optDouble("outros")
                )
            }
            root.optJSONArray("agua")?.let { arr ->
                registrosAgua = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RegistroAgua(o.getLong("id"), o.getString("data"), o.getString("fonte"), o.getString("cond"), o.optString("prob"), o.optString("prov"))
                }
            }
            root.optJSONArray("sanitario")?.let { arr ->
                calendarioSanitario = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RegistroSanitario(o.getLong("id"), o.getString("grupo"), o.getString("proc"), o.getString("data"), o.optString("prox"), o.optString("resp"))
                }
            }
            root.optJSONArray("metas")?.let { arr ->
                metas = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    MetaPropriedade(o.getLong("id"), o.getString("obj"), o.getString("prazo"), o.optString("rec"), o.optString("acoes"), o.optString("sit"))
                }
            }
            root.optJSONArray("investimentos")?.let { arr ->
                investimentos = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    InvestimentoPlanejado(o.getLong("id"), o.getString("inv"), o.optString("nec"), o.getDouble("custo"), o.optString("prio"), o.optString("prazo"))
                }
            }
            root.optJSONArray("rotina")?.let { arr ->
                rotinaSemanal = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    TarefaSemanal(o.getLong("id"), o.getString("ativ"), o.optString("resp"), o.optString("freq"), o.optString("per"), o.optBoolean("done"))
                }
            }
            carregarTabelasFixasPadrao()
        } catch (_: Exception) {
            carregarDadosPadrao()
        }
    }

    private fun carregarTabelasFixasPadrao() {
        planoAlimentar = listOf(
            PlanejamentoAlimentar("pa1", "Período chuvoso", "Pastagem nativa, capineira e sorgo", "Produzir silagem e feno", "Ensilar sorgo e adubar palma"),
            PlanejamentoAlimentar("pa2", "Transição para estiagem", "Restolhos culturais e palma", "Evitar queda brusca do leite", "Inventariar estoque de silagem"),
            PlanejamentoAlimentar("pa3", "Período seco", "Silagem, palma e concentrado", "Controlar custo por litro", "Fracionar trato 3x/dia"),
            PlanejamentoAlimentar("pa4", "Retorno das chuvas", "Rebrota inicial do pasto", "Transição alimentar gradual", "Preparar áreas de plantio")
        )
        avaliacaoMensal = listOf(
            AvaliacaoMensalItem("am1", "Produção de leite", "Média estável no mês", "Calor intenso à tarde", "Manter sombra e água fresca"),
            AvaliacaoMensalItem("am2", "Receitas e despesas", "Registros atualizados no app", "Separar gastos pessoais", "Revisar caixa semanalmente"),
            AvaliacaoMensalItem("am3", "Custos de produção", "Alimentação pesa ~70% do custo", "Preço do concentrado", "Ampliar uso de palma forrageira"),
            AvaliacaoMensalItem("am4", "Disponibilidade de água", "Poço em operação regular", "Queda de vazão na seca", "Revisar bomba e reservatório"),
            AvaliacaoMensalItem("am5", "Saúde dos animais", "Vacinação em dia", "Controle de mastite", "Manter teste da caneca telada")
        )
    }

    private fun carregarDadosPadrao() {
        propriedade = PropriedadeInfo()
        producoes = listOf(
            RegistroProducao(1L, "08/12/2026", 106.0, 69.0, "Rotina normal, entrega ao laticínio"),
            RegistroProducao(2L, "07/12/2026", 104.0, 66.0, "Novo lote de silagem de sorgo")
        )
        receitas = listOf(
            RegistroReceita(1L, "05/12/2026", "Entrega Laticínio Vale do Jaguaribe", 1180.0, 2832.00),
            RegistroReceita(2L, "20/11/2026", "Venda quinzenal + queijaria", 1150.0, 2702.50)
        )
        despesas = listOf(
            RegistroDespesa(1L, "04/12/2026", "Ração concentrada (milho e soja)", CategoriaDespesa.ALIMENTACAO, 3450.00),
            RegistroDespesa(2L, "02/12/2026", "Energia elétrica (ordenha e bomba)", CategoriaDespesa.OPERACIONAL, 620.00),
            RegistroDespesa(3L, "28/11/2026", "Vacinas e vermífugos", CategoriaDespesa.SANIDADE, 390.00)
        )
        custosMensais = CustosProducaoMensal()
        registrosAgua = listOf(
            RegistroAgua(1L, "08/12/2026", "Poço Artesiano", "Alerta", "Redução de vazão no fim da tarde", "Bombear em dois turnos e revisar bomba")
        )
        calendarioSanitario = listOf(
            RegistroSanitario(1L, "Rebanho Geral", "Vacinação Clostridioses", "14/11/2026", "14/05/2027", "Produtor / Técnico SENAR"),
            RegistroSanitario(2L, "Vacas em Lactação", "Teste de Mastite (CMT)", "01/12/2026", "15/12/2026", "Produtor")
        )
        metas = listOf(
            MetaPropriedade(1L, "Registrar 100% das despesas e calcular custo/litro", "Curto prazo", "App LeiteGestão", "Anotar compras semanalmente", "Em andamento"),
            MetaPropriedade(2L, "Ampliar reserva de palma forrageira para a seca", "Médio prazo", "Esterco e hora-trator", "Plantar 0,5 ha adensado", "A iniciar")
        )
        investimentos = listOf(
            InvestimentoPlanejado(1L, "Reservatório elevado 10.000L", "Autonomia hídrica na seca", 3800.0, "Alta", "Jan/2027"),
            InvestimentoPlanejado(2L, "Forrageira trituradora elétrica", "Agilizar corte de palma/capim", 4500.0, "Alta", "Mar/2027")
        )
        rotinaSemanal = listOf(
            TarefaSemanal(1L, "Ordenha e registro da produção", "Produtor e Filho", "Diária", "05:00 e 16:00", true),
            TarefaSemanal(2L, "Verificação da água e bomba do poço", "Filho", "Diária", "Manhã e Tarde", true),
            TarefaSemanal(3L, "Registro das despesas no app", "Esposa", "Semanal", "Domingo", false),
            TarefaSemanal(4L, "Avaliação mensal dos resultados", "Toda a família", "Mensal", "Fim do mês", false)
        )
        carregarTabelasFixasPadrao()
    }
}

// ============================================================================
// 3. ACTIVITY E NAVEGAÇÃO PRINCIPAL (5 ABAS DO GUIA PRÁTICO)
// ============================================================================

enum class AbaApp(val label: String, val icon: ImageVector) {
    INICIO("Início", Icons.Default.Home),
    PRODUCAO("Produção", Icons.Default.WaterDrop),
    FINANCAS("Finanças", Icons.Default.AttachMoney),
    MANEJO("Manejo", Icons.Default.Eco),
    PLANO("Metas", Icons.Default.Checklist)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF1B5E20),
                    onPrimary = Color.White,
                    secondary = Color(0xFFB45309),
                    surfaceVariant = Color(0xFFE8F5E9)
                )
            ) {
                LeiteGestaoMainScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeiteGestaoMainScreen(vm: LeiteGestaoViewModel = viewModel()) {
    var abaSelecionada by remember { mutableStateOf(AbaApp.INICIO) }
    var mostrarSobre by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B5E20),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text("LeiteGestão Morada Nova", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Guia Prático • SENAR Morada Nova-CE", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC8E6C9))
                    }
                },
                actions = {
                    IconButton(onClick = { mostrarSobre = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Sobre o TCC")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                AbaApp.entries.forEach { aba ->
                    NavigationBarItem(
                        selected = abaSelecionada == aba,
                        onClick = { abaSelecionada = aba },
                        icon = { Icon(aba.icon, contentDescription = aba.label) },
                        label = { Text(aba.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (abaSelecionada) {
                AbaApp.INICIO -> TelaInicioPropriedade(vm)
                AbaApp.PRODUCAO -> TelaProducaoDiaria(vm)
                AbaApp.FINANCAS -> TelaFinanceiroCustos(vm)
                AbaApp.MANEJO -> TelaManejoAguaSaude(vm)
                AbaApp.PLANO -> TelaPlanoRotina(vm)
            }
        }

        if (mostrarSobre) {
            AlertDialog(
                onDismissRequest = { mostrarSobre = false },
                title = { Text("Sobre o Guia Prático (TCC)", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Baseado no TCC: 'Planejamento Estratégico para Propriedades Rurais Familiares Produtoras de Leite no Município de Morada Nova-CE: Guia Prático de Gestão'.\n\n" +
                        "Autores: Marcelo Bezerra Furtado e Francisco Marcelo da Silva Mariano.\n" +
                        "Tutora: Profa. Dra. Keivianne da Silva Lima Reges (SENAR, 2026)."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { mostrarSobre = false }) { Text("Fechar") }
                }
            )
        }
    }
}

// ============================================================================
// 4. TELAS DOS MÓDULOS (QUADROS 1 A 12)
// ============================================================================

@Composable
fun TelaInicioPropriedade(vm: LeiteGestaoViewModel) {
    var editando by remember { mutableStateOf(false) }
    var nome by remember(vm.propriedade) { mutableStateOf(vm.propriedade.nomeResponsavel) }
    var loc by remember(vm.propriedade) { mutableStateOf(vm.propriedade.localizacao) }
    var vacas by remember(vm.propriedade) { mutableStateOf(vm.propriedade.vacasLactacao.toString()) }
    var agua by remember(vm.propriedade) { mutableStateOf(vm.propriedade.fonteAgua) }
    var alim by remember(vm.propriedade) { mutableStateOf(vm.propriedade.fontesAlimentacao) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Indicadores da Propriedade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(Modifier.weight(1f), "Média Diária", FormatUtils.litros(vm.mediaDiariaLitros))
                KpiCard(Modifier.weight(1f), "Custo / Litro", FormatUtils.moeda(vm.custoPorLitro))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(Modifier.weight(1f), "Saldo Mês", FormatUtils.moeda(vm.saldoCaixa))
                KpiCard(Modifier.weight(1f), "Média / Vaca", FormatUtils.litros(vm.mediaPorVaca))
            }
        }

        // Quadro 1: Identificação da Propriedade
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quadro 1 – Identificação da Propriedade", fontWeight = FontWeight.Bold)
                        TextButton(onClick = { editando = !editando }) {
                            Text(if (editando) "Cancelar" else "Editar")
                        }
                    }

                    if (editando) {
                        OutlinedTextField(value = nome, onValueChange = { nome = it }, label = { Text("Responsável") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Localização") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = vacas,
                            onValueChange = { vacas = it },
                            label = { Text("Vacas em lactação") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = agua, onValueChange = { agua = it }, label = { Text("Fonte de água") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = alim, onValueChange = { alim = it }, label = { Text("Alimentação do rebanho") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                vm.salvarPropriedade(
                                    vm.propriedade.copy(
                                        nomeResponsavel = nome,
                                        localizacao = loc,
                                        vacasLactacao = vacas.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                        fonteAgua = agua,
                                        fontesAlimentacao = alim
                                    )
                                )
                                editando = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Salvar Cadastro") }
                    } else {
                        Text("Responsável: ${vm.propriedade.nomeResponsavel}")
                        Text("Local: ${vm.propriedade.localizacao} (${vm.propriedade.tempoAtividade})")
                        Text("Rebanho em lactação: ${vm.propriedade.vacasLactacao} vacas")
                        Text("Água: ${vm.propriedade.fonteAgua}")
                        Text("Alimentação: ${vm.propriedade.fontesAlimentacao}")
                    }
                }
            }
        }

        // Quadro 12: Avaliação Mensal do Planejamento
        item {
            Text("Quadro 12 – Avaliação Mensal do Planejamento", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(vm.avaliacaoMensal, key = { it.id }) { av ->
            Card {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(av.aspecto, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20))
                    Text("Resultado: ${av.resultado}", style = MaterialTheme.typography.bodySmall)
                    Text("Dificuldade: ${av.dificuldade}", style = MaterialTheme.typography.bodySmall)
                    Text("Ação: ${av.acaoNecessaria}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }
        }

        item {
            OutlinedButton(onClick = { vm.restaurarExemploTCC() }, modifier = Modifier.fillMaxWidth()) {
                Text("Restaurar Dados de Exemplo (Morada Nova-CE)")
            }
        }
    }
}

@Composable
fun KpiCard(modifier: Modifier = Modifier, titulo: String, valor: String) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TelaProducaoDiaria(vm: LeiteGestaoViewModel) {
    var data by remember { mutableStateOf(FormatUtils.dataHoje()) }
    var manha by remember { mutableStateOf("") }
    var tarde by remember { mutableStateOf("") }
    var obs by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quadro 2 – Controle Diário da Produção", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = data, onValueChange = { data = it }, label = { Text("Data") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manha, onValueChange = { manha = it }, label = { Text("Manhã (L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tarde, onValueChange = { tarde = it }, label = { Text("Tarde (L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = obs, onValueChange = { obs = it }, label = { Text("Observações") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.adicionarProducao(
                                data,
                                manha.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                tarde.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                obs
                            )
                            manha = ""; tarde = ""; obs = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Registrar Ordenha") }
                }
            }
        }
        items(vm.producoes, key = { it.id }) { p ->
            Card {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.data} • Total: ${FormatUtils.litros(p.totalLitros)}", fontWeight = FontWeight.Bold)
                        Text("Manhã: ${FormatUtils.litros(p.manhaLitros)} | Tarde: ${FormatUtils.litros(p.tardeLitros)}", style = MaterialTheme.typography.bodySmall)
                        if (p.observacao.isNotBlank()) Text(p.observacao, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { vm.removerProducao(p.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remover")
                    }
                }
            }
        }
    }
}

@Composable
fun TelaFinanceiroCustos(vm: LeiteGestaoViewModel) {
    var desc by remember { mutableStateOf("") }
    var valor by remember { mutableStateOf("") }
    var litros by remember { mutableStateOf("") }
    var isReceita by remember { mutableStateOf(false) }
    var catSelecionada by remember { mutableStateOf(CategoriaDespesa.ALIMENTACAO) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quadro 5: Diagnóstico de Custo por Litro
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Quadro 5 – Custo Estimado de Produção", fontWeight = FontWeight.Bold)
                    Text("Custo Total Mensal: ${FormatUtils.moeda(vm.custosMensais.totalGeral)}")
                    Text(
                        "Custo por Litro: ${FormatUtils.moeda(vm.custoPorLitro)} / L",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309)
                    )
                    val percAlim = if (vm.custosMensais.totalGeral > 0)
                        (vm.custosMensais.totalAlimentacao / vm.custosMensais.totalGeral) * 100 else 0.0
                    Text("Peso da alimentação no custo: ${String.format(Locale("pt", "BR"), "%.1f%%", percAlim)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Quadros 3 e 4: Lançamentos
        item {
            Card {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quadros 3 e 4 – Receitas e Despesas", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isReceita, onClick = { isReceita = false }, label = { Text("Despesa") })
                        FilterChip(selected = isReceita, onClick = { isReceita = true }, label = { Text("Receita (Venda)") })
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = valor, onValueChange = { valor = it }, label = { Text("Valor (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth()
                    )
                    if (isReceita) {
                        OutlinedTextField(
                            value = litros, onValueChange = { litros = it }, label = { Text("Litros vendidos (L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(CategoriaDespesa.ALIMENTACAO, CategoriaDespesa.SANIDADE, CategoriaDespesa.OPERACIONAL).forEach { cat ->
                                FilterChip(
                                    selected = catSelecionada == cat,
                                    onClick = { catSelecionada = cat },
                                    label = { Text(cat.titulo) }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val v = valor.replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (isReceita) {
                                val l = litros.replace(",", ".").toDoubleOrNull() ?: 0.0
                                vm.adicionarReceita(FormatUtils.dataHoje(), desc, l, v)
                            } else {
                                vm.adicionarDespesa(FormatUtils.dataHoje(), desc, catSelecionada, v)
                            }
                            desc = ""; valor = ""; litros = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Salvar Movimentação") }
                }
            }
        }

        items(vm.receitas, key = { "r_${it.id}" }) { r ->
            Card {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(r.descricao, fontWeight = FontWeight.Bold)
                        Text("${r.data} • ${FormatUtils.litros(r.litrosVendidos)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("+ ${FormatUtils.moeda(r.valorRecebido)}", color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold)
                }
            }
        }

        items(vm.despesas, key = { "d_${it.id}" }) { d ->
            Card {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(d.descricao, fontWeight = FontWeight.Bold)
                        Text("${d.data} • ${d.categoria.titulo}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("- ${FormatUtils.moeda(d.valor)}", color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TelaManejoAguaSaude(vm: LeiteGestaoViewModel) {
    var fonte by remember { mutableStateOf("Poço Artesiano") }
    var condicao by remember { mutableStateOf("Normal") }
    var problema by remember { mutableStateOf("") }
    var providencia by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quadro 7: Controle da Disponibilidade de Água
        item {
            Card {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quadro 7 – Disponibilidade de Água (Estiagem)", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = fonte, onValueChange = { fonte = it }, label = { Text("Fonte (Poço / Bomba / Açude)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Normal", "Alerta", "Crítico").forEach { st ->
                            FilterChip(selected = condicao == st, onClick = { condicao = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(value = problema, onValueChange = { problema = it }, label = { Text("Problema identificado") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = providencia, onValueChange = { providencia = it }, label = { Text("Providência adotada") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.adicionarRegistroAgua(fonte, condicao, problema, providencia)
                            problema = ""; providencia = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Registrar Vistoria da Água") }
                }
            }
        }
        items(vm.registrosAgua, key = { it.id }) { ag ->
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${ag.fonte} • ${ag.condicao} (${ag.data})", fontWeight = FontWeight.Bold)
                    if (ag.problema.isNotBlank()) Text("Problema: ${ag.problema}", style = MaterialTheme.typography.bodySmall)
                    if (ag.providencia.isNotBlank()) Text("Providência: ${ag.providencia}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Quadro 6: Planejamento Alimentar Sazonal
        item {
            Text("Quadro 6 – Planejamento Alimentar Sazonal", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
        items(vm.planoAlimentar, key = { it.id }) { pa ->
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(pa.periodo, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20))
                    Text("Disponível: ${pa.alimentosDisponiveis}", style = MaterialTheme.typography.bodySmall)
                    Text("Providência: ${pa.providencias}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Quadro 8: Calendário Sanitário
        item {
            Text("Quadro 8 – Calendário Sanitário", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
        items(vm.calendarioSanitario, key = { it.id }) { san ->
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${san.procedimento} (${san.grupoAnimal})", fontWeight = FontWeight.Bold)
                    Text("Realizado: ${san.dataRealizada} | Próximo: ${san.proximaData}", style = MaterialTheme.typography.bodySmall)
                    Text("Responsável: ${san.responsavel}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun TelaPlanoRotina(vm: LeiteGestaoViewModel) {
    var novaMeta by remember { mutableStateOf("") }
    var prazo by remember { mutableStateOf("Curto prazo") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quadro 9: Metas
        item {
            Card {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quadro 9 – Metas Estratégicas", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = novaMeta, onValueChange = { novaMeta = it }, label = { Text("Novo objetivo") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = prazo, onValueChange = { prazo = it }, label = { Text("Prazo") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.adicionarMeta(novaMeta, prazo, "Recursos próprios", "Acompanhamento mensal")
                            novaMeta = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Adicionar Meta") }
                }
            }
        }
        items(vm.metas, key = { it.id }) { meta ->
            Card {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(meta.objetivo, fontWeight = FontWeight.Bold)
                        Text("${meta.prazo} • ${meta.acoes}", style = MaterialTheme.typography.bodySmall)
                    }
                    AssistChip(
                        onClick = { vm.avancarStatusMeta(meta.id) },
                        label = { Text(meta.situacao) }
                    )
                }
            }
        }

        // Quadro 10: Prioridades de Investimentos
        item {
            Text("Quadro 10 – Planejamento de Investimentos", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
        items(vm.investimentos, key = { it.id }) { inv ->
            Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${inv.investimento} (${FormatUtils.moeda(inv.custoEstimado)})", fontWeight = FontWeight.Bold)
                    Text("Prioridade: ${inv.prioridade} • Prazo: ${inv.prazo}", style = MaterialTheme.typography.bodySmall)
                    Text(inv.necessidade, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Quadro 11: Organização Semanal das Atividades
        item {
            Text("Quadro 11 – Rotina Semanal da Família", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
        items(vm.rotinaSemanal, key = { it.id }) { tarefa ->
            Card {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = tarefa.concluida, onCheckedChange = { vm.alternarTarefaSemanal(tarefa.id) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tarefa.atividade, fontWeight = FontWeight.Medium)
                        Text("${tarefa.responsavel} • ${tarefa.frequencia} (${tarefa.periodo})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}