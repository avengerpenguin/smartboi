package com.avengerpenguin.smartboi.index;

import org.apache.lucene.codecs.KnnVectorsFormat;
import org.apache.lucene.codecs.lucene104.Lucene104Codec;
import org.apache.lucene.codecs.lucene99.Lucene99HnswVectorsFormat;

class HighDimensionsLucene104Codec extends Lucene104Codec {
    public HighDimensionsLucene104Codec() {
        super(Mode.BEST_SPEED);
    }

    @Override
    public KnnVectorsFormat getKnnVectorsFormatForField(String field) {
        final int maxConn = 16;
        final int beamWidth = 100;
        KnnVectorsFormat knnFormat = new Lucene99HnswVectorsFormat(maxConn, beamWidth);
        return new HighDimensionKnnVectorsFormat(knnFormat, 1536);
    }
}
