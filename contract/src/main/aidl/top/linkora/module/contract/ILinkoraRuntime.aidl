package top.linkora.module.contract;

/** Preview runtime boundary. Large data must use a future bounded stream API. */
interface ILinkoraRuntime {
    int protocolVersion();
    String descriptor();
    String execute(String request);
    String status(String sessionId);
    String stop(String sessionId);
}

