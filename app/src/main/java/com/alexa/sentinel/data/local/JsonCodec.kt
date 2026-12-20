package com.alexa.sentinel.data.local

import com.alexa.sentinel.domain.model.EvidenceItem
import com.alexa.sentinel.domain.model.IndicatorSeverity
import com.alexa.sentinel.domain.model.MatchedSpan
import com.alexa.sentinel.domain.model.ScamCategory
import com.alexa.sentinel.domain.model.UrlFinding
import org.json.JSONArray
import org.json.JSONObject

internal object JsonCodec {

    fun encodeStrings(items: List<String>): String {
        val array = JSONArray()
        items.forEach { array.put(it) }
        return array.toString()
    }

    fun decodeStrings(json: String): List<String> = runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) add(array.optString(i))
        }
    }.getOrDefault(emptyList())

    fun encodeEvidence(items: List<EvidenceItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("description", item.description)
                    .put("matchedText", item.matchedText)
                    .put("weight", item.weight)
                    .put("severity", item.severity.name)
                    .put("category", item.category.name)
            )
        }
        return array.toString()
    }

    fun decodeEvidence(json: String): List<EvidenceItem> = runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    EvidenceItem(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        description = obj.optString("description"),
                        matchedText = obj.optString("matchedText"),
                        weight = obj.optInt("weight"),
                        severity = runCatching {
                            IndicatorSeverity.valueOf(obj.optString("severity"))
                        }.getOrDefault(IndicatorSeverity.LOW),
                        category = runCatching {
                            ScamCategory.valueOf(obj.optString("category"))
                        }.getOrDefault(ScamCategory.NONE)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun encodeUrlFindings(items: List<UrlFinding>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("rawUrl", item.rawUrl)
                    .put("host", item.host)
                    .put("scheme", item.scheme)
                    .put("indicators", JSONArray(item.indicators))
                    .put("explanations", JSONArray(item.explanations))
                    .put("riskScore", item.riskScore)
            )
        }
        return array.toString()
    }

    fun decodeUrlFindings(json: String): List<UrlFinding> = runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    UrlFinding(
                        rawUrl = obj.optString("rawUrl"),
                        host = obj.optString("host"),
                        scheme = obj.optString("scheme"),
                        indicators = obj.optJSONArray("indicators")?.let { arr ->
                            List(arr.length()) { idx -> arr.optString(idx) }
                        }.orEmpty(),
                        explanations = obj.optJSONArray("explanations")?.let { arr ->
                            List(arr.length()) { idx -> arr.optString(idx) }
                        }.orEmpty(),
                        riskScore = obj.optInt("riskScore")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun encodeSpans(items: List<MatchedSpan>): String {
        val array = JSONArray()
        items.forEach { span ->
            array.put(
                JSONObject()
                    .put("start", span.start)
                    .put("end", span.end)
                    .put("phrase", span.phrase)
                    .put("severity", span.severity.name)
            )
        }
        return array.toString()
    }

    fun decodeSpans(json: String): List<MatchedSpan> = runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    MatchedSpan(
                        start = obj.optInt("start"),
                        end = obj.optInt("end"),
                        phrase = obj.optString("phrase"),
                        severity = runCatching {
                            IndicatorSeverity.valueOf(obj.optString("severity"))
                        }.getOrDefault(IndicatorSeverity.LOW)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
