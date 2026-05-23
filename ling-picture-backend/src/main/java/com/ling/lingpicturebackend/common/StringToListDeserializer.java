package com.ling.lingpicturebackend.common;

import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.List;

/**
 * 自定义反序列化器：将前端传来的数组或JSON字符串统一转换为List<String>
 */
public class StringToListDeserializer extends JsonDeserializer<List<String>> {

    @Override
    public List<String> deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode node = p.getCodec().readTree(p);

        // 如果前端传的是数组 ["tag1", "tag2"]
        if (node.isArray()) {
            return JSONUtil.toList(node.toString(), String.class);
        }

        // 如果前端传的是JSON字符串 "[\"tag1\", \"tag2\"]"
        if (node.isTextual()) {
            String text = node.asText();
            if (text != null && !text.isEmpty()) {
                return JSONUtil.toList(text, String.class);
            }
        }

        return null;
    }
}
