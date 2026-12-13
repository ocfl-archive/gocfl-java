open module org.gocfl.utils {
    requires org.slf4j;
    requires static org.bouncycastle.provider;

    exports org.gocfl.utils.concurrentwriter;
    exports org.gocfl.utils.checksum;
}
