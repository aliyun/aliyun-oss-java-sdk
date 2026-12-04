/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package com.aliyun.oss.common.comm;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.zip.CheckedInputStream;

import org.junit.Assert;
import org.junit.Test;

import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.internal.OSSHeaders;

/** Unit tests for the Range-GET CRC skip in {@link ResponseChecksumHandler}. */
public class ResponseChecksumHandlerTest {

    private final ResponseChecksumHandler handler = new ResponseChecksumHandler();

    @Test
    public void testSkipsCrcForRangeGet() throws Exception {
        ServiceClient.Request request = new ServiceClient.Request();
        request.setMethod(HttpMethod.GET);
        request.getHeaders().put(OSSHeaders.RANGE, "bytes=0-99");

        InputStream content = new ByteArrayInputStream(new byte[10]);
        ResponseMessage response = new ResponseMessage(request);
        response.setContent(content);

        handler.handle(response);

        // Range GET: the raw stream must be kept as-is (no CheckedInputStream).
        Assert.assertSame(content, response.getContent());
        Assert.assertFalse(response.getContent() instanceof CheckedInputStream);
    }

    @Test
    public void testWrapsCrcForNonRangeGet() throws Exception {
        ServiceClient.Request request = new ServiceClient.Request();
        request.setMethod(HttpMethod.GET);

        ResponseMessage response = new ResponseMessage(request);
        response.setContent(new ByteArrayInputStream(new byte[10]));

        handler.handle(response);

        Assert.assertTrue(response.getContent() instanceof CheckedInputStream);
    }

    @Test
    public void testWrapsCrcForNonGetWithRangeHeader() throws Exception {
        ServiceClient.Request request = new ServiceClient.Request();
        request.setMethod(HttpMethod.PUT);
        request.getHeaders().put(OSSHeaders.RANGE, "bytes=0-99");

        ResponseMessage response = new ResponseMessage(request);
        response.setContent(new ByteArrayInputStream(new byte[10]));

        handler.handle(response);

        // Only GET requests skip the CRC; a Range header on another method is
        // not expected, but it must not disable the CRC wrapper.
        Assert.assertTrue(response.getContent() instanceof CheckedInputStream);
    }

    @Test
    public void testNullContentIsIgnored() throws Exception {
        ServiceClient.Request request = new ServiceClient.Request();
        request.setMethod(HttpMethod.GET);
        request.getHeaders().put(OSSHeaders.RANGE, "bytes=0-99");

        ResponseMessage response = new ResponseMessage(request);

        handler.handle(response);

        Assert.assertNull(response.getContent());
    }
}