package org.heigit.ors.routing.graphhopper.extensions.util.parsers.wheelchair;

import com.graphhopper.reader.ReaderWay;
import com.graphhopper.routing.ev.IntEncodedValue;
import com.graphhopper.routing.ev.WheelchairSmoothness;
import com.graphhopper.storage.IntsRef;
import org.heigit.ors.routing.graphhopper.extensions.WheelchairAttributes;
import org.heigit.ors.routing.graphhopper.extensions.WheelchairTypesEncoder;
import org.heigit.ors.routing.graphhopper.extensions.storages.builders.WheelchairGraphStorageBuilder;

public class WheelchairSmoothnessParser extends WheelchairBaseParser {
    public static final String TAG_NAME = "smoothness";

    public WheelchairSmoothnessParser(){
        this.encoder = WheelchairSmoothness.create();
    }

    @Override
    public IntsRef handleWayTags(IntsRef edgeFlags, ReaderWay way, boolean ferry, IntsRef relationFlags) {
        WheelchairAttributesBuilder builder = new WheelchairAttributesBuilder();
        WheelchairAttributes at = builder.compute(way);

        if (at.getSmoothnessType() > -1)
            setInt(edgeFlags, at.getSmoothnessType());

        return edgeFlags;
        //return defaultHandleWayTags(edgeFlags, way, TAG_NAME, WheelchairTypesEncoder::getSmoothnessType);
    }
}
