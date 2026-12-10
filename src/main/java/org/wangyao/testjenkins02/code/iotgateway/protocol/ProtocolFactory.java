package org.wangyao.testjenkins02.code.iotgateway.protocol;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Component
public class ProtocolFactory {

    private final Map<String, ProtocolParser> parserMap =
            new HashMap<>();

    public ProtocolFactory(List<ProtocolParser> parsers) {

        for (ProtocolParser parser : parsers) {
            String type = parser.getProtocolType();

            if (parserMap.containsKey(type)) {
                throw new IllegalStateException(
                        "重复注册协议：" + type
                );
            }

            parserMap.put(type, parser);
        }
    }

    public ProtocolParser getParser(String protocolType) {

        ProtocolParser parser = parserMap.get(protocolType);

        if (parser == null) {
            throw new IllegalArgumentException(
                    "不支持的协议：" + protocolType
            );
        }

        return parser;
    }
}