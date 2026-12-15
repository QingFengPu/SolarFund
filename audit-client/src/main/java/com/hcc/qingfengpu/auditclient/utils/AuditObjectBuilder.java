package com.hcc.qingfengpu.auditclient.utils;

import com.hcc.qingfengpu.auditclient.dto.AuditObjectMessage;

public class AuditObjectBuilder {

    public static AuditObjectMessage create(
            String objectDomain,
            String objectType,
            String objectId) {

        AuditObjectMessage object = new AuditObjectMessage();
        object.setObjectDomain(objectDomain);
        object.setObjectType(objectType);
        object.setObjectId(objectId);

        return object;
    }
}