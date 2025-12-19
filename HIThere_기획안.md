# HIThere - 단국대 근거리 채팅 서비스 기획안

**버전**: 1.0
**작성일**: 2025-01-19
**타겟**: 단국대학교 학생
**플랫폼**: Android

---

## 목차

1. [서비스 개요](#1-서비스-개요)
2. [시스템 아키텍처](#2-시스템-아키텍처)
3. [데이터베이스 설계 (MongoDB)](#3-데이터베이스-설계-mongodb)
4. [Backend API 설계](#4-backend-api-설계)
5. [WebSocket 통신 프로토콜](#5-websocket-통신-프로토콜-설계)
6. [Android 앱 아키텍처 (MVVM)](#6-android-앱-아키텍처-설계-mvvm--clean-architecture)
7. [보안 및 프라이버시](#7-보안-및-프라이버시-정책)
8. [UI/UX 디자인 가이드](#8-uiux-디자인-가이드)
9. [구현 로드맵](#9-구현-로드맵)
10. [예상 비용](#10-예상-비용-및-리소스)
11. [위험 요소](#11-위험-요소-및-대응)
12. [성공 지표](#12-성공-지표-kpi)

---

## 1. 서비스 개요

### 1.1 서비스명
**HIThere** (Hi + There의 합성어, 단국대 "안녕"의 의미)

### 1.2 핵심 가치 제안
- 캠퍼스 내 즉각적인 소셜 연결
- 익명성 기반의 부담 없는 대화
- 위치 기반 실시간 매칭으로 오프라인 연결 가능성

### 1.3 요구사항 분석 및 개선 제안

| 항목 | 원본 요구사항 | 개선 제안 | 사유 |
|------|--------------|----------|------|
| 매칭 반경 | 50m | 100-500m 가변 설정 | 50m는 실내 건물에서 매칭 풀이 너무 작음 |
| 매칭 방식 | 완전 랜덤 | 선호도 기반 옵션 추가 | 사용자 경험 개선 |
| 인증 | 미명시 | 단국대 이메일 필수 인증 | 타겟 사용자 검증 필수 |
| 안전장치 | 미명시 | 신고/차단/제한 시스템 | 악용 방지 필수 |
| 위치 갱신 | 미명시 | 30초-1분 주기 | 배터리 소모와 정확도 균형 |

---

## 2. 시스템 아키텍처

### 2.1 전체 아키텍처

```
┌─────────────────────────────────────────────────────────────┐
│                     Android Client (MVVM)                    │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐   │
│  │   View   │→│ViewModel │→│Repository│→│  Service │   │
│  └──────────┘  └──────────┘  └──────────┘  └──────────┘   │
│                      ↓              ↓             ↓          │
│              LiveData/Flow   Room Cache   Retrofit/Socket   │
└────────────────────────┬────────────────────────────────────┘
                         │
                    ┌────┴────┐
              HTTPS │         │ WSS
                    ↓         ↓
┌──────────────────────────────────────────────────────────────┐
│                    API Gateway (Nginx)                        │
│                  ┌──────────┴──────────┐                     │
│              REST API              WebSocket                  │
└───────────────────┬──────────────────────┬───────────────────┘
                    ↓                      ↓
┌─────────────────────────────┐  ┌────────────────────────────┐
│   Application Server        │  │   WebSocket Server         │
│   (Spring Boot / Node.js)   │  │   (Native WebSocket)       │
│                             │  │                            │
│  ┌────────────────────┐    │  │  ┌──────────────────────┐ │
│  │ Auth Service       │    │  │  │ Chat Handler         │ │
│  │ User Service       │    │  │  │ Presence Manager     │ │
│  │ Match Service      │    │  │  │ Connection Pool      │ │
│  │ Location Service   │    │  │  │ Heartbeat Monitor    │ │
│  │ Chat Service       │    │  │  └──────────────────────┘ │
│  └────────────────────┘    │  └────────────┬───────────────┘
└──────────┬──────────────────┘               │
           │                                  │
           ↓                                  ↓
┌──────────────────────────────────────────────────────────────┐
│                      Data Layer                               │
│  ┌─────────────┐                       ┌─────────────┐       │
│  │  MongoDB    │                       │  Firebase   │       │
│  │ (Geospatial,│                       │   (Auth)    │       │
│  │ Aggregation,│                       └─────────────┘       │
│  │ Cache)      │                                             │
│  └─────────────┘                                             │
└──────────────────────────────────────────────────────────────┘
```

### 2.2 기술 스택

#### Backend
```yaml
framework: Spring Boot 3.2 (Kotlin) | Node.js 20 (TypeScript)
api: REST (Spring WebFlux) + GraphQL (Optional)
realtime: Native WebSocket (RFC 6455) with Ping/Pong heartbeat
database:
  primary: MongoDB 7.0 + Geospatial Queries (2dsphere) + Aggregation Pipeline
  cache: MongoDB In-Memory Cache + Aggregation (no Redis)
  search: Elasticsearch 8 (optional, chat history)
auth: Firebase Authentication + JWT
storage: AWS S3 | Firebase Storage (profile images)
push: Firebase Cloud Messaging (FCM)
deployment: Docker + Kubernetes | AWS ECS
monitoring: Prometheus + Grafana, Sentry
```

#### Android Frontend
```yaml
language: Kotlin 1.9
architecture: MVVM + Clean Architecture
di: Hilt (Dagger)
async: Coroutines + Flow
network:
  http: Retrofit2 + OkHttp3
  socket: OkHttp WebSocket (Native WebSocket)
  serialization: Kotlinx.serialization
local_db: Room 2.6
paging: Paging 3
image: Coil
location: Google Play Services Location API
auth: Firebase Auth SDK
reactive: LiveData + Flow
ui: Jetpack Compose | XML (Material 3)
```

---

## 3. 데이터베이스 설계 (MongoDB)

### 3.1 컬렉션 구조 다이어그램

```
┌─────────────────────┐         ┌──────────────────────┐
│   users             │         │   chatRooms          │
├─────────────────────┤         ├──────────────────────┤
│ _id: ObjectId       │────┐    │ _id: ObjectId        │
│ firebaseUid         │    │    │ participants[]       │
│ email               │    │    │   - userId           │
│ nickname            │    │    │   - joinedAt         │
│ profileImage        │    │    │   - lastReadAt       │
│ studentId           │    │    │   - isBlocked        │
│ location            │    │    │ lastMessage          │
│   - type: Point     │    │    │ status               │
│   - coordinates[]   │    │    │ createdAt            │
│ locationUpdatedAt   │    │    │ updatedAt            │
│ matchRadius         │    │    └──────────────────────┘
│ isActive            │    │
│ createdAt           │    │    ┌──────────────────────┐
│ updatedAt           │    │    │   messages           │
└─────────────────────┘    │    ├──────────────────────┤
                           │    │ _id: ObjectId        │
                           │    │ chatRoomId           │
                           │    │ senderId             │
                           ├───→│ content              │
                           │    │ messageType          │
                           │    │ isRead               │
                           │    │ readAt               │
                           │    │ createdAt            │
                           │    └──────────────────────┘
                           │
                           │    ┌──────────────────────┐
                           └───→│   matchHistory       │
                                ├──────────────────────┤
                                │ _id: ObjectId        │
                                │ userId               │
                                │ matchedUserId        │
                                │ location             │
                                │   - type: Point      │
                                │   - coordinates[]    │
                                │ distance             │
                                │ chatRoomId           │
                                │ matchedAt            │
                                └──────────────────────┘
```

### 3.2 MongoDB 스키마 상세 설계

#### 3.2.1 Users Collection

```javascript
// Collection: users
{
  _id: ObjectId("507f1f77bcf86cd799439011"),
  firebaseUid: "firebase_uid_string_128",
  email: "student@dankook.ac.kr",
  nickname: "익명123",
  profileImage: "https://storage.googleapis.com/...",
  studentId: "32xxxxxx",

  // GeoJSON Format for MongoDB Geospatial Queries
  location: {
    type: "Point",
    coordinates: [127.xxxxx, 37.xxxxx] // [longitude, latitude]
  },
  locationUpdatedAt: ISODate("2024-01-01T12:00:00Z"),

  matchRadius: 200, // meters
  isActive: true,

  // FCM Push Notification (다중 기기 지원)
  devices: [
    {
      deviceId: "device_unique_id_123",
      fcmToken: "fcm_token_string_here",
      platform: "android", // android, ios
      appVersion: "1.0.0",
      lastActive: ISODate("2024-01-01T12:00:00Z"),
      createdAt: ISODate("2024-01-01T00:00:00Z")
    }
  ],

  // Preferences
  preferences: {
    receiveNotifications: true,
    showOnlineStatus: true,
    notificationTypes: {
      newMatch: true,
      newMessage: true,
      readReceipt: false
    }
  },

  // Metadata
  createdAt: ISODate("2024-01-01T00:00:00Z"),
  updatedAt: ISODate("2024-01-01T12:00:00Z")
}

// Indexes
db.users.createIndex({ firebaseUid: 1 }, { unique: true });
db.users.createIndex({ email: 1 }, { unique: true });
db.users.createIndex({ studentId: 1 }, { unique: true });
db.users.createIndex({ location: "2dsphere" }); // Geospatial index
db.users.createIndex({ isActive: 1, locationUpdatedAt: -1 });
db.users.createIndex({ "devices.fcmToken": 1 }); // FCM token lookup
db.users.createIndex({ "devices.deviceId": 1 }); // Device ID lookup
```

#### 3.2.2 Chat Rooms Collection

```javascript
// Collection: chatRooms
{
  _id: ObjectId("507f1f77bcf86cd799439012"),

  // Embedded participants (빠른 조회)
  participants: [
    {
      userId: ObjectId("507f1f77bcf86cd799439011"),
      nickname: "익명123",
      profileImage: "https://...",
      joinedAt: ISODate("2024-01-01T10:00:00Z"),
      lastReadAt: ISODate("2024-01-01T12:00:00Z"),
      lastReadMessageId: ObjectId("507f1f77bcf86cd799439015"),
      isBlocked: false
    },
    {
      userId: ObjectId("507f1f77bcf86cd799439013"),
      nickname: "익명456",
      profileImage: "https://...",
      joinedAt: ISODate("2024-01-01T10:00:00Z"),
      lastReadAt: ISODate("2024-01-01T11:50:00Z"),
      lastReadMessageId: ObjectId("507f1f77bcf86cd799439014"),
      isBlocked: false
    }
  ],

  // Denormalized last message (빠른 리스트 조회)
  lastMessage: {
    messageId: ObjectId("507f1f77bcf86cd799439015"),
    senderId: ObjectId("507f1f77bcf86cd799439011"),
    content: "안녕하세요!",
    messageType: "text",
    sentAt: ISODate("2024-01-01T12:00:00Z")
  },

  status: "active", // active, archived, reported

  createdAt: ISODate("2024-01-01T10:00:00Z"),
  updatedAt: ISODate("2024-01-01T12:00:00Z")
}

// Indexes
db.chatRooms.createIndex({ "participants.userId": 1, updatedAt: -1 });
db.chatRooms.createIndex({ status: 1, updatedAt: -1 });
db.chatRooms.createIndex({ "lastMessage.sentAt": -1 });
```

#### 3.2.3 Messages Collection

```javascript
// Collection: messages
{
  _id: ObjectId("507f1f77bcf86cd799439015"),
  chatRoomId: ObjectId("507f1f77bcf86cd799439012"),
  senderId: ObjectId("507f1f77bcf86cd799439011"),

  content: "안녕하세요!",
  messageType: "text", // text, image, system

  // Read receipts
  isRead: false,
  readAt: null,
  readBy: [], // [userId1, userId2] for group chats (future)

  // Metadata
  createdAt: ISODate("2024-01-01T12:00:00Z")
}

// Indexes
db.messages.createIndex({ chatRoomId: 1, createdAt: -1 });
db.messages.createIndex({ senderId: 1, createdAt: -1 });
db.messages.createIndex({ chatRoomId: 1, isRead: 1 });

// TTL Index for auto-deletion (optional, 90 days)
db.messages.createIndex(
  { createdAt: 1 },
  { expireAfterSeconds: 7776000 }
);
```

#### 3.2.4 Match History Collection

```javascript
// Collection: matchHistory
{
  _id: ObjectId("507f1f77bcf86cd799439016"),
  userId: ObjectId("507f1f77bcf86cd799439011"),
  matchedUserId: ObjectId("507f1f77bcf86cd799439013"),

  // Location at match time
  location: {
    type: "Point",
    coordinates: [127.xxxxx, 37.xxxxx]
  },
  distance: 87.5, // meters

  chatRoomId: ObjectId("507f1f77bcf86cd799439012"),
  matchedAt: ISODate("2024-01-01T10:00:00Z")
}

// Indexes
db.matchHistory.createIndex({ userId: 1, matchedAt: -1 });
db.matchHistory.createIndex({ userId: 1, matchedUserId: 1 });
db.matchHistory.createIndex({ location: "2dsphere" });
```

#### 3.2.5 Reports Collection

```javascript
// Collection: reports
{
  _id: ObjectId("507f1f77bcf86cd799439017"),
  reporterId: ObjectId("507f1f77bcf86cd799439011"),
  reportedUserId: ObjectId("507f1f77bcf86cd799439013"),
  chatRoomId: ObjectId("507f1f77bcf86cd799439012"),

  reason: "inappropriate_content", // harassment, spam, inappropriate_content, fake_profile
  description: "부적절한 내용 전송",

  status: "pending", // pending, reviewed, actioned, dismissed

  // Admin notes
  reviewedBy: null,
  reviewedAt: null,
  adminNotes: "",

  createdAt: ISODate("2024-01-01T12:00:00Z")
}

// Indexes
db.reports.createIndex({ reportedUserId: 1, status: 1 });
db.reports.createIndex({ reporterId: 1, createdAt: -1 });
db.reports.createIndex({ status: 1, createdAt: -1 });
```

### 3.3 Geospatial Query 예시

```javascript
// 1. 반경 200m 내 활성 사용자 찾기
db.users.find({
  location: {
    $near: {
      $geometry: {
        type: "Point",
        coordinates: [127.xxxxx, 37.xxxxx] // [longitude, latitude]
      },
      $maxDistance: 200 // meters
    }
  },
  isActive: true,
  _id: { $ne: currentUserId } // 자신 제외
});

// 2. 거리 계산과 함께 조회
db.users.aggregate([
  {
    $geoNear: {
      near: {
        type: "Point",
        coordinates: [127.xxxxx, 37.xxxxx]
      },
      distanceField: "distance",
      maxDistance: 500,
      spherical: true,
      query: { isActive: true }
    }
  },
  {
    $match: { _id: { $ne: currentUserId } }
  },
  {
    $limit: 10
  }
]);
```

### 3.4 MongoDB 캐싱 및 최적화 전략

#### 3.4.1 인메모리 캐싱 (애플리케이션 레벨)

```javascript
// User Online Status Cache (In-Memory with TTL)
const onlineUsersCache = new Map();
// key: userId, value: { isOnline: true, lastSeen: timestamp, ttl: 300s }

// Location Cache (Hot data in Memory)
const locationCache = new Map();
// key: userId, value: { longitude, latitude, updatedAt, ttl: 300s }

// Unread Count Cache
const unreadCountCache = new Map();
// key: "roomId:userId", value: { count: 5, ttl: 3600s }
```

#### 3.4.2 MongoDB Aggregation 활용

```javascript
// 1. 근처 활성 사용자 조회 (Aggregation으로 캐싱 효과)
db.users.aggregate([
  {
    $geoNear: {
      near: { type: "Point", coordinates: [127.xxxxx, 37.xxxxx] },
      distanceField: "distance",
      maxDistance: 200,
      spherical: true,
      query: {
        isActive: true,
        locationUpdatedAt: { $gte: new Date(Date.now() - 300000) } // 5분 이내
      }
    }
  },
  { $limit: 50 },
  { $project: { _id: 1, nickname: 1, distance: 1 } }
]);

// 2. 읽지 않은 메시지 수 계산 (Aggregation)
db.messages.aggregate([
  {
    $match: {
      chatRoomId: ObjectId("..."),
      senderId: { $ne: currentUserId },
      isRead: false
    }
  },
  {
    $group: {
      _id: "$chatRoomId",
      unreadCount: { $sum: 1 }
    }
  }
]);

// 3. 채팅방 목록 with 최신 메시지 (Lookup)
db.chatRooms.aggregate([
  {
    $match: {
      "participants.userId": currentUserId,
      status: "active"
    }
  },
  {
    $lookup: {
      from: "messages",
      let: { roomId: "$_id" },
      pipeline: [
        { $match: { $expr: { $eq: ["$chatRoomId", "$$roomId"] } } },
        { $sort: { createdAt: -1 } },
        { $limit: 1 }
      ],
      as: "lastMessageDetails"
    }
  },
  {
    $unwind: { path: "$lastMessageDetails", preserveNullAndEmptyArrays: true }
  },
  { $sort: { "lastMessageDetails.createdAt": -1 } }
]);
```

#### 3.4.3 Connection Pool 최적화

```yaml
MongoDB Connection Settings:
  minPoolSize: 10
  maxPoolSize: 100
  maxIdleTimeMS: 30000
  waitQueueTimeoutMS: 5000

Aggregation Cache:
  - Pipeline 결과를 애플리케이션 메모리에 짧은 시간(30초-5분) 캐싱
  - 위치 기반 쿼리는 결과를 1-2분간 캐싱
  - 읽지 않은 메시지 수는 메시지 수신 시마다 갱신
```

---

## 4. Backend API 설계

### 4.1 REST API 엔드포인트

#### 4.1.1 인증 (Authentication)

```yaml
POST /api/v1/auth/register
Description: 회원가입 (단국대 이메일 인증)
Request:
  {
    "email": "student@dankook.ac.kr",
    "password": "********",
    "nickname": "익명123",
    "studentId": "32xxxxxx"
  }
Response: 201 Created
  {
    "userId": "507f1f77bcf86cd799439011",
    "email": "student@dankook.ac.kr",
    "nickname": "익명123",
    "token": "eyJhbGc...",
    "refreshToken": "eyJhbGc..."
  }
Errors:
  - 400: Invalid email domain (must be @dankook.ac.kr)
  - 409: Email already exists

---

POST /api/v1/auth/login
Description: 로그인
Request:
  {
    "email": "student@dankook.ac.kr",
    "password": "********"
  }
Response: 200 OK
  {
    "userId": "507f1f77bcf86cd799439011",
    "token": "eyJhbGc...",
    "refreshToken": "eyJhbGc...",
    "expiresIn": 3600
  }
Errors:
  - 401: Invalid credentials
  - 403: Account suspended

---

POST /api/v1/auth/refresh
Description: 토큰 갱신
Headers:
  Authorization: Bearer {refreshToken}
Response: 200 OK
  {
    "token": "eyJhbGc...",
    "refreshToken": "eyJhbGc...",
    "expiresIn": 3600
  }

---

POST /api/v1/auth/logout
Description: 로그아웃
Headers:
  Authorization: Bearer {token}
Response: 204 No Content
```

#### 4.1.2 사용자 (User)

```yaml
GET /api/v1/users/me
Description: 내 프로필 조회
Headers:
  Authorization: Bearer {token}
Response: 200 OK
  {
    "id": "507f1f77bcf86cd799439011",
    "email": "student@dankook.ac.kr",
    "nickname": "익명123",
    "profileImage": "https://...",
    "studentId": "32xxxxxx",
    "matchRadius": 200,
    "createdAt": "2024-01-01T00:00:00Z"
  }

---

PATCH /api/v1/users/me
Description: 프로필 업데이트
Request:
  {
    "nickname": "새닉네임",
    "profileImage": "https://...",
    "matchRadius": 300
  }
Response: 200 OK
  {
    "id": "507f1f77bcf86cd799439011",
    "nickname": "새닉네임",
    "profileImage": "https://...",
    "matchRadius": 300
  }

---

PUT /api/v1/users/me/location
Description: 위치 업데이트
Request:
  {
    "latitude": 37.xxxxx,
    "longitude": 127.xxxxx,
    "accuracy": 10.5
  }
Response: 200 OK
  {
    "updated": true,
    "nearbyCount": 5,
    "timestamp": "2024-01-01T00:00:00Z"
  }
Rate Limit: 120 requests/hour

---

POST /api/v1/users/me/devices
Description: FCM 토큰 등록 (기기 등록)
Request:
  {
    "deviceId": "device_unique_id_123",
    "fcmToken": "fcm_token_string_here",
    "platform": "android",
    "appVersion": "1.0.0"
  }
Response: 201 Created
  {
    "deviceId": "device_unique_id_123",
    "registered": true,
    "timestamp": "2024-01-01T00:00:00Z"
  }
Errors:
  - 400: Invalid device data
  - 409: Device already registered (will update FCM token)

---

DELETE /api/v1/users/me/devices/{deviceId}
Description: 기기 등록 해제 (로그아웃 시)
Response: 204 No Content
Errors:
  - 404: Device not found

---

PATCH /api/v1/users/me/preferences
Description: 알림 설정 변경
Request:
  {
    "receiveNotifications": true,
    "notificationTypes": {
      "newMatch": true,
      "newMessage": true,
      "readReceipt": false
    }
  }
Response: 200 OK
  {
    "preferences": {
      "receiveNotifications": true,
      "showOnlineStatus": true,
      "notificationTypes": {
        "newMatch": true,
        "newMessage": true,
        "readReceipt": false
      }
    }
  }
```

#### 4.1.3 매칭 (Matching)

```yaml
POST /api/v1/matches/find
Description: 근처 사용자와 랜덤 매칭
Headers:
  Authorization: Bearer {token}
Request:
  {
    "latitude": 37.xxxxx,
    "longitude": 127.xxxxx,
    "radius": 200
  }
Response: 200 OK (Match found)
  {
    "matched": true,
    "chatRoomId": "507f1f77bcf86cd799439012",
    "matchedUser": {
      "userId": "507f1f77bcf86cd799439013",
      "nickname": "익명456",
      "profileImage": "https://...",
      "distance": 87.5
    },
    "matchedAt": "2024-01-01T00:00:00Z"
  }
Response: 200 OK (No match)
  {
    "matched": false,
    "nearbyCount": 0,
    "message": "주변에 매칭 가능한 사용자가 없습니다"
  }
Errors:
  - 400: Location required
  - 429: Too many match requests (max 10/hour)

---

GET /api/v1/matches/nearby
Description: 근처 활성 사용자 수 조회
Query Params:
  - latitude: 37.xxxxx
  - longitude: 127.xxxxx
  - radius: 200 (default)
Response: 200 OK
  {
    "count": 8,
    "radius": 200,
    "canMatch": true
  }
```

#### 4.1.4 채팅방 (Chat Rooms)

```yaml
GET /api/v1/chatrooms
Description: 내 채팅방 목록 조회 (Cursor Pagination)
Query Params:
  - cursor: {lastRoomId} (optional)
  - limit: 20 (default, max: 50)
Response: 200 OK
  {
    "rooms": [
      {
        "id": "507f1f77bcf86cd799439012",
        "lastMessage": {
          "content": "안녕하세요!",
          "sentAt": "2024-01-01T12:00:00Z",
          "isRead": false
        },
        "otherUser": {
          "userId": "507f1f77bcf86cd799439013",
          "nickname": "익명456",
          "profileImage": "https://..."
        },
        "unreadCount": 3,
        "createdAt": "2024-01-01T10:00:00Z"
      }
    ],
    "nextCursor": "507f1f77bcf86cd799439011",
    "hasMore": true
  }

---

GET /api/v1/chatrooms/{roomId}
Description: 채팅방 상세 조회
Response: 200 OK
  {
    "id": "507f1f77bcf86cd799439012",
    "createdAt": "2024-01-01T10:00:00Z",
    "participants": [
      {
        "userId": "507f1f77bcf86cd799439011",
        "nickname": "익명123",
        "profileImage": "https://..."
      },
      {
        "userId": "507f1f77bcf86cd799439013",
        "nickname": "익명456",
        "profileImage": "https://..."
      }
    ],
    "status": "active"
  }
Errors:
  - 403: Not a participant
  - 404: Room not found

---

DELETE /api/v1/chatrooms/{roomId}
Description: 채팅방 나가기
Response: 204 No Content
```

#### 4.1.5 메시지 (Messages)

```yaml
GET /api/v1/chatrooms/{roomId}/messages
Description: 채팅 메시지 목록 조회 (Cursor Pagination)
Query Params:
  - cursor: {lastMessageId} (optional)
  - limit: 50 (default, max: 100)
Response: 200 OK
  {
    "messages": [
      {
        "id": "507f1f77bcf86cd799439015",
        "senderId": "507f1f77bcf86cd799439013",
        "content": "안녕하세요!",
        "messageType": "text",
        "createdAt": "2024-01-01T12:00:00Z",
        "isRead": true,
        "readAt": "2024-01-01T12:01:00Z"
      }
    ],
    "nextCursor": "507f1f77bcf86cd799439014",
    "hasMore": true
  }

---

POST /api/v1/chatrooms/{roomId}/messages
Description: 메시지 전송 (실제로는 WebSocket 사용 권장)
Request:
  {
    "content": "안녕하세요!",
    "messageType": "text"
  }
Response: 201 Created
  {
    "id": "507f1f77bcf86cd799439016",
    "senderId": "507f1f77bcf86cd799439011",
    "content": "안녕하세요!",
    "messageType": "text",
    "createdAt": "2024-01-01T12:05:00Z",
    "isRead": false
  }

---

PUT /api/v1/chatrooms/{roomId}/read
Description: 메시지 읽음 처리
Request:
  {
    "lastReadMessageId": "507f1f77bcf86cd799439015"
  }
Response: 200 OK
  {
    "readCount": 5,
    "lastReadAt": "2024-01-01T12:10:00Z"
  }
```

#### 4.1.6 신고 (Reports)

```yaml
POST /api/v1/reports
Description: 사용자 신고
Request:
  {
    "reportedUserId": "507f1f77bcf86cd799439013",
    "chatRoomId": "507f1f77bcf86cd799439012",
    "reason": "inappropriate_content",
    "description": "부적절한 내용 전송"
  }
Response: 201 Created
  {
    "reportId": "507f1f77bcf86cd799439017",
    "status": "pending",
    "createdAt": "2024-01-01T12:00:00Z"
  }

---

POST /api/v1/chatrooms/{roomId}/block
Description: 채팅방 사용자 차단
Response: 200 OK
  {
    "blocked": true,
    "blockedUserId": "507f1f77bcf86cd799439013"
  }
```

### 4.2 API 응답 표준 포맷

```typescript
// Success Response
{
  "success": true,
  "data": { ... },
  "timestamp": "2024-01-01T12:00:00Z"
}

// Error Response
{
  "success": false,
  "error": {
    "code": "INVALID_LOCATION",
    "message": "위치 정보가 유효하지 않습니다",
    "details": { ... }
  },
  "timestamp": "2024-01-01T12:00:00Z"
}

// Pagination Response
{
  "success": true,
  "data": [ ... ],
  "pagination": {
    "cursor": "next_cursor_value",
    "hasMore": true,
    "limit": 20
  },
  "timestamp": "2024-01-01T12:00:00Z"
}
```

---

## 5. WebSocket 통신 프로토콜 설계

### 5.1 WebSocket 연결 아키텍처 (Native WebSocket RFC 6455)

```
Client (Android)                Server (Native WebSocket)
     │                                    │
     ├──[1] WebSocket Handshake          │
     │     Upgrade: websocket             │
     │     Sec-WebSocket-Key: ...         │
     │     Authorization: Bearer {token}  │
     │────────────────────────────────────>│
     │                                    │
     │<───[2] 101 Switching Protocols────┤
     │     Upgrade: websocket             │
     │     Connection: Upgrade            │
     │                                    │
     ├──[3] Authenticate                  │
     │  {"type":"auth","token":"..."}    │
     │────────────────────────────────────>│
     │                                    │
     │<───[4] Auth Success + Session ID──┤
     │  {"type":"auth_success","sid":"..."}
     │                                    │
     ├──[5] Subscribe to room             │
     │  {"type":"subscribe","roomId":"..."}
     │────────────────────────────────────>│
     │                                    │
     │<───[6] Subscription confirmed─────┤
     │                                    │
     │◄────[Ping/Pong Heartbeat 30s]────►│
     │                                    │
     ├──[7] Send message                  │
     │  {"type":"message","data":{...}}   │
     │────────────────────────────────────>│
     │                                    │
     │<───[8] Message ACK────────────────┤
     │  {"type":"ack","msgId":"..."}     │
     │                                    │
     │                  [Server broadcasts to room participants]
     │                                    │
     │<───[9] Receive message────────────┤
     │  {"type":"message","data":{...}}   │
     │                                    │
     ├──[10] Send read receipt            │
     │────────────────────────────────────>│
     │                                    │
     │<───[11] Read receipt broadcasted──┤
     │                                    │
```

### 5.2 연결 관리 및 Heartbeat

#### 5.2.1 Heartbeat (Ping/Pong) 메커니즘

```yaml
Heartbeat Configuration:
  interval: 30초
  timeout: 10초
  max_missed: 3회

Server → Client Ping:
  - 서버가 30초마다 Ping 프레임 전송
  - Opcode: 0x9 (Ping)
  - Payload: timestamp

Client → Server Pong:
  - 클라이언트가 Ping 수신 시 즉시 Pong 응답
  - Opcode: 0xA (Pong)
  - Payload: 동일한 timestamp 반환

Connection Monitoring:
  - 3회 연속 Pong 미수신 시 연결 종료
  - 클라이언트 측에서도 Pong 미수신 감지
  - 자동 재연결 로직 실행
```

#### 5.2.2 백엔드 레이스 컨디션 해결

```kotlin
// Spring Boot WebSocket Handler
@Component
class WebSocketConnectionManager {
    // Thread-safe ConcurrentHashMap으로 소켓 인스턴스 관리
    private val connections = ConcurrentHashMap<String, WebSocketSession>()
    private val userSessions = ConcurrentHashMap<String, MutableSet<String>>()

    // ReentrantLock을 사용한 동기화
    private val locks = ConcurrentHashMap<String, ReentrantLock>()

    fun addConnection(userId: String, sessionId: String, session: WebSocketSession) {
        val lock = locks.computeIfAbsent(userId) { ReentrantLock() }
        lock.lock()
        try {
            // 1. 기존 세션 정리
            userSessions[userId]?.forEach { oldSessionId ->
                connections[oldSessionId]?.let { oldSession ->
                    if (oldSession.isOpen) {
                        // 중복 로그인 처리: 기존 세션에 알림 후 종료
                        oldSession.sendMessage(TextMessage(
                            """{"type":"duplicate_login","message":"다른 기기에서 로그인"}"""
                        ))
                        oldSession.close(CloseStatus.NORMAL)
                    }
                }
                connections.remove(oldSessionId)
            }

            // 2. 새 세션 등록
            connections[sessionId] = session
            userSessions.computeIfAbsent(userId) { ConcurrentHashMap.newKeySet() }
                .add(sessionId)

            logger.info("Connection added: userId=$userId, sessionId=$sessionId")
        } finally {
            lock.unlock()
        }
    }

    fun removeConnection(sessionId: String) {
        val session = connections.remove(sessionId)
        session?.let {
            // userId 역조회
            userSessions.entries.find { it.value.contains(sessionId) }?.let { entry ->
                val userId = entry.key
                val lock = locks.computeIfAbsent(userId) { ReentrantLock() }
                lock.lock()
                try {
                    entry.value.remove(sessionId)
                    if (entry.value.isEmpty()) {
                        userSessions.remove(userId)
                        locks.remove(userId)
                    }
                } finally {
                    lock.unlock()
                }
            }
        }
    }

    // 메시지 전송 시 동기화
    fun sendToUser(userId: String, message: String) {
        userSessions[userId]?.forEach { sessionId ->
            connections[sessionId]?.let { session ->
                synchronized(session) { // WebSocketSession은 thread-safe하지 않음
                    if (session.isOpen) {
                        try {
                            session.sendMessage(TextMessage(message))
                        } catch (e: Exception) {
                            logger.error("Failed to send message: $e")
                            removeConnection(sessionId)
                        }
                    }
                }
            }
        }
    }
}

// Heartbeat 관리자
@Component
class HeartbeatManager(
    private val connectionManager: WebSocketConnectionManager
) {
    private val lastPongTimes = ConcurrentHashMap<String, Long>()

    @Scheduled(fixedDelay = 30000) // 30초마다
    fun sendPing() {
        val now = System.currentTimeMillis()
        connectionManager.getAllSessions().forEach { (sessionId, session) ->
            synchronized(session) {
                if (session.isOpen) {
                    try {
                        // Ping 전송 (WebSocket Ping frame)
                        session.sendMessage(PingMessage(ByteBuffer.wrap(now.toString().toByteArray())))

                        // Pong 타임아웃 체크
                        val lastPong = lastPongTimes[sessionId] ?: now
                        if (now - lastPong > 90000) { // 90초 (3회 실패)
                            logger.warn("Heartbeat timeout for session: $sessionId")
                            session.close(CloseStatus.GOING_AWAY)
                            connectionManager.removeConnection(sessionId)
                        }
                    } catch (e: Exception) {
                        logger.error("Heartbeat error: $e")
                        connectionManager.removeConnection(sessionId)
                    }
                }
            }
        }
    }

    fun recordPong(sessionId: String) {
        lastPongTimes[sessionId] = System.currentTimeMillis()
    }
}
```

#### 5.2.3 메시지 전송 동기화

```kotlin
// 채팅방 메시지 브로드캐스트
class ChatMessageService(
    private val connectionManager: WebSocketConnectionManager,
    private val messageRepository: MessageRepository
) {
    // 메시지 전송 큐 (순서 보장)
    private val messageQueues = ConcurrentHashMap<String, LinkedBlockingQueue<Message>>()

    suspend fun broadcastMessage(chatRoomId: String, message: Message) = coroutineScope {
        // 1. DB에 저장 (단일 트랜잭션)
        val savedMessage = messageRepository.save(message)

        // 2. 참가자 조회 (MongoDB Aggregation)
        val participants = chatRoomRepository.getParticipants(chatRoomId)

        // 3. 각 참가자에게 전송 (병렬 처리)
        participants.map { userId ->
            async {
                val messageJson = Json.encodeToString(savedMessage)
                connectionManager.sendToUser(userId, messageJson)
            }
        }.awaitAll()
    }
}
```

### 5.3 Native WebSocket 프로토콜 설계

#### 5.3.1 연결 및 인증 이벤트

```json
// Client → Server: Authentication
{
  "type": "auth",
  "token": "jwt_token_here"
}

// Server → Client: Authentication Success
{
  "type": "auth_success",
  "data": {
    "userId": "507f1f77bcf86cd799439011",
    "sessionId": "session_id_123",
    "timestamp": "2024-01-01T12:00:00Z"
  }
}

// Server → Client: Authentication Error
{
  "type": "auth_error",
  "error": {
    "code": "INVALID_TOKEN",
    "message": "Invalid or expired token"
  }
}

// Client → Server: Subscribe to Room
{
  "type": "subscribe",
  "roomId": "507f1f77bcf86cd799439012"
}

// Server → Client: Subscription Success
{
  "type": "subscribe_success",
  "roomId": "507f1f77bcf86cd799439012"
}
```

#### 5.3.2 채팅 메시지 이벤트

```json
// [Client → Server] Send Message
{
  "type": "message",
  "data": {
    "chatRoomId": "507f1f77bcf86cd799439012",
    "content": "안녕하세요!",
    "messageType": "text",
    "tempId": "client_temp_id_123"
  }
}

// [Server → Client] Message ACK (전송 확인)
{
  "type": "message_ack",
  "data": {
    "tempId": "client_temp_id_123",
    "messageId": "507f1f77bcf86cd799439015",
    "status": "sent",
    "timestamp": "2024-01-01T12:00:00Z"
  }
}

// [Server → Client] Receive New Message
{
  "type": "message",
  "data": {
    "_id": "507f1f77bcf86cd799439016",
    "chatRoomId": "507f1f77bcf86cd799439012",
    "senderId": "507f1f77bcf86cd799439013",
    "senderNickname": "익명456",
    "senderProfileImage": "https://...",
    "content": "반갑습니다!",
    "messageType": "text",
    "createdAt": "2024-01-01T12:01:00Z",
    "isRead": false
  }
}
```

#### 5.3.3 읽음 처리 이벤트

```json
// [Client → Server] Mark Messages as Read
{
  "type": "read_receipt",
  "data": {
    "chatRoomId": "507f1f77bcf86cd799439012",
    "messageIds": ["507f1f77bcf86cd799439015", "507f1f77bcf86cd799439016"]
  }
}

// [Server → Client] Read Receipt Broadcast
{
  "type": "read_receipt",
  "data": {
    "chatRoomId": "507f1f77bcf86cd799439012",
    "userId": "507f1f77bcf86cd799439013",
    "messageIds": ["507f1f77bcf86cd799439015"],
    "readAt": "2024-01-01T12:02:00Z"
  }
}
```

#### 5.3.4 타이핑 인디케이터

```json
// [Client → Server] User is Typing
{
  "type": "typing",
  "data": {
    "chatRoomId": "507f1f77bcf86cd799439012",
    "isTyping": true
  }
}

// [Server → Client] Other User Typing Status
{
  "type": "typing",
  "data": {
    "chatRoomId": "507f1f77bcf86cd799439012",
    "userId": "507f1f77bcf86cd799439013",
    "nickname": "익명456",
    "isTyping": true
  }
}
```

#### 5.3.5 매칭 알림

```json
// [Server → Client] New Match Notification
{
  "type": "match_new",
  "data": {
    "chatRoomId": "507f1f77bcf86cd799439012",
    "matchedUser": {
      "userId": "507f1f77bcf86cd799439013",
      "nickname": "익명456",
      "profileImage": "https://...",
      "distance": 87.5
    },
    "matchedAt": "2024-01-01T12:00:00Z"
  }
}
```

#### 5.3.6 Heartbeat (Ping/Pong)

```json
// [Server → Client] Ping (WebSocket Ping Frame)
// Opcode: 0x9, Payload: timestamp

// [Client → Server] Pong (WebSocket Pong Frame)
// Opcode: 0xA, Payload: same timestamp

// Heartbeat Monitoring
{
  "type": "heartbeat_timeout",
  "data": {
    "message": "Connection timeout - no pong received",
    "lastPongTime": "2024-01-01T12:00:00Z"
  }
}
```

### 5.4 에러 처리

```json
// Error Message Format
{
  "type": "error",
  "error": {
    "code": "ROOM_NOT_FOUND",
    "message": "Chat room not found",
    "timestamp": "2024-01-01T12:00:00Z",
    "details": {}
  }
}

// Error Codes
{
  "AUTH_FAILED": "Authentication failed",
  "ROOM_NOT_FOUND": "Chat room not found",
  "PERMISSION_DENIED": "Permission denied",
  "RATE_LIMIT": "Rate limit exceeded",
  "INVALID_MESSAGE": "Invalid message format",
  "USER_BLOCKED": "User is blocked",
  "CONNECTION_LOST": "Connection lost",
  "HEARTBEAT_TIMEOUT": "Heartbeat timeout"
}
```

---

## 6. Android 앱 아키텍처 설계 (MVVM + Clean Architecture)

### 6.1 프로젝트 구조

```
app/
├── presentation/          # Presentation Layer (UI)
│   ├── auth/
│   │   ├── login/
│   │   │   ├── LoginFragment.kt
│   │   │   ├── LoginViewModel.kt
│   │   │   └── LoginViewState.kt
│   │   └── register/
│   │       ├── RegisterFragment.kt
│   │       ├── RegisterViewModel.kt
│   │       └── RegisterViewState.kt
│   ├── match/
│   │   ├── MatchFragment.kt
│   │   ├── MatchViewModel.kt
│   │   └── MatchViewState.kt
│   ├── chatlist/
│   │   ├── ChatListFragment.kt
│   │   ├── ChatListViewModel.kt
│   │   ├── ChatListAdapter.kt
│   │   └── ChatListViewState.kt
│   ├── chatroom/
│   │   ├── ChatRoomFragment.kt
│   │   ├── ChatRoomViewModel.kt
│   │   ├── MessageAdapter.kt
│   │   └── ChatRoomViewState.kt
│   └── profile/
│       ├── ProfileFragment.kt
│       ├── ProfileViewModel.kt
│       └── ProfileViewState.kt
│
├── domain/               # Domain Layer (Business Logic)
│   ├── model/           # Domain Models
│   │   ├── User.kt
│   │   ├── ChatRoom.kt
│   │   ├── Message.kt
│   │   └── Match.kt
│   ├── repository/      # Repository Interfaces
│   │   ├── AuthRepository.kt
│   │   ├── UserRepository.kt
│   │   ├── ChatRepository.kt
│   │   └── MatchRepository.kt
│   └── usecase/         # Use Cases
│       ├── auth/
│       │   ├── LoginUseCase.kt
│       │   └── RegisterUseCase.kt
│       ├── match/
│       │   ├── FindMatchUseCase.kt
│       │   └── GetNearbyUsersUseCase.kt
│       ├── chat/
│       │   ├── GetChatRoomsUseCase.kt
│       │   ├── GetMessagesUseCase.kt
│       │   ├── SendMessageUseCase.kt
│       │   └── MarkAsReadUseCase.kt
│       └── location/
│           └── UpdateLocationUseCase.kt
│
├── data/                # Data Layer
│   ├── repository/      # Repository Implementations
│   │   ├── AuthRepositoryImpl.kt
│   │   ├── UserRepositoryImpl.kt
│   │   ├── ChatRepositoryImpl.kt
│   │   └── MatchRepositoryImpl.kt
│   ├── source/
│   │   ├── remote/      # Remote Data Sources
│   │   │   ├── api/
│   │   │   │   ├── AuthApi.kt
│   │   │   │   ├── UserApi.kt
│   │   │   │   ├── ChatApi.kt
│   │   │   │   └── MatchApi.kt
│   │   │   ├── dto/     # Data Transfer Objects
│   │   │   │   ├── request/
│   │   │   │   └── response/
│   │   │   └── socket/
│   │   │       ├── SocketManager.kt
│   │   │       ├── SocketEventHandler.kt
│   │   │       └── SocketEvents.kt
│   │   └── local/       # Local Data Sources
│   │       ├── database/
│   │       │   ├── AppDatabase.kt
│   │       │   ├── dao/
│   │       │   │   ├── UserDao.kt
│   │       │   │   ├── ChatRoomDao.kt
│   │       │   │   └── MessageDao.kt
│   │       │   └── entity/
│   │       │       ├── UserEntity.kt
│   │       │       ├── ChatRoomEntity.kt
│   │       │       └── MessageEntity.kt
│   │       └── preferences/
│   │           └── AppPreferences.kt
│   └── mapper/          # Data Mappers
│       ├── UserMapper.kt
│       ├── ChatMapper.kt
│       └── MessageMapper.kt
│
└── di/                  # Dependency Injection (Hilt)
    ├── AppModule.kt
    ├── NetworkModule.kt
    ├── DatabaseModule.kt
    ├── RepositoryModule.kt
    └── UseCaseModule.kt
```

### 6.2 MVVM 패턴 핵심 구현

#### 6.2.1 ViewModel 예시

```kotlin
@HiltViewModel
class ChatRoomViewModel @Inject constructor(
    private val getMessagesUseCase: GetMessagesUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val markAsReadUseCase: MarkAsReadUseCase,
    private val socketManager: SocketManager,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chatRoomId: String = savedStateHandle["chatRoomId"] ?: ""

    // StateFlow for UI state
    private val _viewState = MutableStateFlow(ChatRoomViewState())
    val viewState: StateFlow<ChatRoomViewState> = _viewState.asStateFlow()

    // SharedFlow for one-time events
    private val _events = MutableSharedFlow<ChatRoomEvent>()
    val events: SharedFlow<ChatRoomEvent> = _events.asSharedFlow()

    // Paging data
    val messages: Flow<PagingData<Message>> = Pager(
        config = PagingConfig(pageSize = 50, enablePlaceholders = false),
        pagingSourceFactory = { MessagePagingSource(chatRoomId, getMessagesUseCase) }
    ).flow.cachedIn(viewModelScope)

    init {
        connectToSocket()
        observeSocketMessages()
    }

    fun sendMessage(content: String) {
        viewModelScope.launch {
            _viewState.update { it.copy(isSending = true) }

            sendMessageUseCase(
                chatRoomId = chatRoomId,
                content = content,
                messageType = MessageType.TEXT
            ).onSuccess { message ->
                socketManager.sendMessage(message)
                _viewState.update { it.copy(isSending = false) }
            }.onFailure { error ->
                _events.emit(ChatRoomEvent.ShowError(error.message))
                _viewState.update { it.copy(isSending = false) }
            }
        }
    }
}

// ViewState
data class ChatRoomViewState(
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val otherUser: User? = null,
    val isOtherUserTyping: Boolean = false
)

// Events
sealed class ChatRoomEvent {
    data class ShowError(val message: String?) : ChatRoomEvent()
    object MessageSent : ChatRoomEvent()
}
```

#### 6.2.2 Repository 구현

```kotlin
class ChatRepositoryImpl @Inject constructor(
    private val chatApi: ChatApi,
    private val chatRoomDao: ChatRoomDao,
    private val messageDao: MessageDao,
    private val chatMapper: ChatMapper
) : ChatRepository {

    override suspend fun getChatRooms(
        cursor: String?,
        limit: Int
    ): Result<PaginatedResponse<ChatRoom>> {
        return try {
            val response = chatApi.getChatRooms(cursor, limit)

            // Cache to local database
            response.data.forEach { chatRoomDto ->
                chatRoomDao.insert(chatMapper.toChatRoomEntity(chatRoomDto))
            }

            Result.success(
                PaginatedResponse(
                    data = response.data.map { chatMapper.toChatRoom(it) },
                    nextCursor = response.nextCursor,
                    hasMore = response.hasMore
                )
            )
        } catch (e: Exception) {
            // Fallback to cached data
            val cachedRooms = chatRoomDao.getAllChatRooms()
                .map { chatMapper.toChatRoom(it) }

            if (cachedRooms.isNotEmpty()) {
                Result.success(
                    PaginatedResponse(
                        data = cachedRooms,
                        nextCursor = null,
                        hasMore = false
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }
}
```

#### 6.2.3 WebSocket Manager (Native WebSocket)

```kotlin
@Singleton
class WebSocketManager @Inject constructor(
    private val appPreferences: AppPreferences,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private var webSocket: WebSocket? = null
    private val messageFlow = MutableSharedFlow<Message>()
    private var heartbeatJob: Job? = null
    private var lastPongTime = AtomicLong(System.currentTimeMillis())

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            Log.d("WebSocket", "Connected")
            authenticate()
            startHeartbeatMonitor()
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            try {
                val wsMessage = json.decodeFromString<WebSocketMessage>(text)
                handleMessage(wsMessage)
            } catch (e: Exception) {
                Log.e("WebSocket", "Parse error: $e")
            }
        }

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
            // Handle binary messages if needed
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            Log.d("WebSocket", "Closing: $code / $reason")
            stopHeartbeatMonitor()
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            Log.d("WebSocket", "Closed: $code / $reason")
            stopHeartbeatMonitor()
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.e("WebSocket", "Error: ${t.message}")
            stopHeartbeatMonitor()
            reconnect()
        }

        // Pong 수신 처리
        override fun onPong(webSocket: WebSocket, payload: ByteString) {
            lastPongTime.set(System.currentTimeMillis())
            Log.d("WebSocket", "Pong received")
        }
    }

    fun connect() {
        val token = appPreferences.getAuthToken() ?: return

        val request = Request.Builder()
            .url("wss://api.hithere.com/ws")
            .addHeader("Authorization", "Bearer $token")
            .build()

        webSocket = okHttpClient.newWebSocket(request, listener)
    }

    private fun authenticate() {
        val token = appPreferences.getAuthToken() ?: return
        val authMessage = WebSocketMessage(
            type = "auth",
            data = mapOf("token" to token)
        )
        sendMessage(authMessage)
    }

    private fun startHeartbeatMonitor() {
        heartbeatJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                delay(30000) // 30초마다

                // Ping 전송
                webSocket?.send(ByteString.of())

                // Pong 타임아웃 체크 (90초)
                val timeSinceLastPong = System.currentTimeMillis() - lastPongTime.get()
                if (timeSinceLastPong > 90000) {
                    Log.w("WebSocket", "Heartbeat timeout")
                    webSocket?.close(1000, "Heartbeat timeout")
                    reconnect()
                    break
                }
            }
        }
    }

    private fun stopHeartbeatMonitor() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    private fun reconnect() {
        CoroutineScope(Dispatchers.IO).launch {
            delay(1000) // 1초 대기
            connect()
        }
    }

    fun sendMessage(message: Message) {
        val wsMessage = WebSocketMessage(
            type = "message",
            data = mapOf(
                "chatRoomId" to message.chatRoomId,
                "content" to message.content,
                "messageType" to message.messageType.name.lowercase(),
                "tempId" to message.tempId
            )
        )
        sendMessage(wsMessage)
    }

    private fun sendMessage(wsMessage: WebSocketMessage) {
        val jsonString = json.encodeToString(wsMessage)
        webSocket?.send(jsonString)
    }

    private fun handleMessage(wsMessage: WebSocketMessage) {
        when (wsMessage.type) {
            "auth_success" -> {
                Log.d("WebSocket", "Authenticated")
            }
            "message" -> {
                val message = parseMessage(wsMessage.data)
                messageFlow.tryEmit(message)
            }
            "message_ack" -> {
                // Handle message ACK
            }
            "error" -> {
                Log.e("WebSocket", "Server error: ${wsMessage.error}")
            }
        }
    }

    fun observeMessages(roomId: String): Flow<Message> {
        return messageFlow.filter { it.chatRoomId == roomId }
    }

    fun disconnect() {
        stopHeartbeatMonitor()
        webSocket?.close(1000, "Normal closure")
        webSocket = null
    }
}

@Serializable
data class WebSocketMessage(
    val type: String,
    val data: Map<String, Any>? = null,
    val error: Map<String, String>? = null
)
```

---

## 7. 보안 및 프라이버시 정책

### 7.1 인증 및 권한 관리

#### 7.1.1 JWT 토큰 전략

```yaml
Access Token:
  type: JWT
  expiry: 1 hour
  storage: Memory only (Not in SharedPreferences)
  payload:
    userId: ObjectId
    email: string
    role: string
    iat: timestamp
    exp: timestamp

Refresh Token:
  type: JWT
  expiry: 30 days
  storage: Encrypted SharedPreferences
  httpOnly: true
  rotation: true
```

#### 7.1.2 Firebase Authentication 통합

```kotlin
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val authApi: AuthApi
) : AuthRepository {

    override suspend fun register(
        email: String,
        password: String,
        nickname: String,
        studentId: String
    ): Result<User> {
        return try {
            // 1. Firebase Authentication
            val firebaseResult = firebaseAuth
                .createUserWithEmailAndPassword(email, password)
                .await()

            val firebaseUid = firebaseResult.user?.uid
                ?: throw Exception("Firebase UID null")

            // 2. Send email verification
            firebaseResult.user?.sendEmailVerification()?.await()

            // 3. Register in backend
            val idToken = firebaseResult.user?.getIdToken(false)?.await()?.token
                ?: throw Exception("ID Token null")

            val response = authApi.register(
                RegisterRequest(
                    firebaseUid = firebaseUid,
                    email = email,
                    nickname = nickname,
                    studentId = studentId,
                    idToken = idToken
                )
            )

            Result.success(response.toUser())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

### 7.2 데이터 보안

#### 7.2.1 암호화 전략

```kotlin
class EncryptionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val encryptedPrefs = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveAuthToken(token: String) {
        encryptedPrefs.edit().putString("auth_token", token).apply()
    }
}
```

#### 7.2.2 HTTPS/TLS 강제

```xml
<!-- res/xml/network_security_config.xml -->
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <domain-config cleartextTrafficPermitted="false">
        <domain includeSubdomains="true">api.hithere.com</domain>
        <pin-set>
            <pin digest="SHA-256">base64_encoded_public_key_hash</pin>
            <pin digest="SHA-256">backup_pin_hash</pin>
        </pin-set>
    </domain-config>
</network-security-config>
```

### 7.3 위치 정보 보호

#### 7.3.1 위치 데이터 처리 정책

```yaml
Location Privacy:
  precision: "정확도 50m로 제한 (랜덤 오프셋)"
  retention: "매칭 완료 후 7일간만 보관"
  sharing: "상대방에게는 대략적 거리만 공유"
  background_tracking: "앱 사용 중에만 위치 수집"
  permission: "FINE_LOCATION (런타임 권한)"

Location Update Strategy:
  foreground: "30초~1분 간격"
  background: "비활성화"
```

#### 7.3.2 위치 난독화 구현

```kotlin
object LocationObfuscator {
    private const val OBFUSCATION_RADIUS_METERS = 50.0

    fun obfuscateLocation(
        latitude: Double,
        longitude: Double
    ): Pair<Double, Double> {
        val randomAngle = Random.nextDouble(0.0, 2 * Math.PI)
        val randomDistance = Random.nextDouble(0.0, OBFUSCATION_RADIUS_METERS)

        val latOffset = (randomDistance / 111320.0) * cos(randomAngle)
        val lonOffset = (randomDistance / (111320.0 * cos(Math.toRadians(latitude)))) * sin(randomAngle)

        return Pair(
            latitude + latOffset,
            longitude + lonOffset
        )
    }
}
```

### 7.4 악용 방지

#### 7.4.1 Rate Limiting

```yaml
Rate Limits (Server-side):
  authentication:
    login: "5 attempts per 15 minutes per IP"
    register: "3 attempts per hour per IP"

  matching:
    find_match: "10 requests per hour per user"
    location_update: "120 requests per hour per user"

  messaging:
    send_message: "100 messages per hour per chat room"

  reporting:
    submit_report: "5 reports per day per user"
```

#### 7.4.2 신고 및 차단 시스템

```kotlin
enum class ReportReason {
    HARASSMENT,
    SPAM,
    INAPPROPRIATE_CONTENT,
    FAKE_PROFILE,
    UNDERAGE,
    OTHER
}

// Auto-ban logic (Backend)
suspend fun processReport(report: Report) {
    val reportCount = reportRepository.getReportCount(report.reportedUserId)

    when {
        reportCount >= 10 -> {
            userRepository.banUser(report.reportedUserId, permanent = true)
        }
        reportCount >= 5 -> {
            userRepository.suspendUser(report.reportedUserId, days = 7)
        }
        reportCount >= 3 -> {
            notificationService.sendWarning(report.reportedUserId)
        }
    }
}
```

### 7.5 데이터 보호 규정 준수

```yaml
User Rights:
  access: "사용자 본인 데이터 조회 가능"
  rectification: "본인 정보 수정 가능"
  erasure: "계정 삭제 요청 (30일 이내 완전 삭제)"
  portability: "데이터 내보내기 (JSON)"

Data Retention:
  messages: "90일 후 자동 삭제 (TTL Index)"
  locations: "매칭 후 7일간 보관"
  user_profiles: "계정 삭제 후 30일 이내 완전 삭제"

Consent:
  required_at_signup: true
  location_tracking: "명시적 동의 필요"
  marketing: "선택적 동의"
```

---

## 8. UI/UX 디자인 가이드

### 8.1 디자인 시스템

#### 8.1.1 컬러 팔레트 (Figma 디자인 시스템)

```kotlin
object AppColors {
    // Primary Colors (Figma Design - Modern Blue)
    val Primary500 = Color(0xFF1D61E7)      // Main Blue
    val Primary400 = Color(0xFF4D81E7)      // Light Blue
    val Primary600 = Color(0xFF0052B4)      // Dark Blue (Icons)

    // Background Colors
    val BackgroundDark = Color(0xFF0D0D1B)  // Dark Navy Background
    val BackgroundLight = Color(0xFFFFFFFF) // White

    // Surface Colors
    val SurfaceWhite = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF1A1C1E)

    // Text Colors
    val TextPrimary = Color(0xFFEEEEEE)     // Off-White (다크 테마용)
    val TextSecondary = Color(0xFF6C7278)   // Gray
    val TextTertiary = Color(0xFFACB5BB)    // Light Gray
    val TextDark = Color(0xFF1A1C1E)        // Dark Gray (라이트 테마용)

    // Status Colors
    val Success = Color(0xFF28A745)
    val Error = Color(0xFFDC3545)
    val Warning = Color(0xFFFFC107)
    val Info = Color(0xFF17A2B8)
}

// 디자인 철학:
// - 다크 네이비 배경 (#0D0D1B)으로 현대적이고 세련된 느낌
// - 블루 계열 Primary 색상으로 신뢰감과 전문성 표현
// - 화이트 카드 컨테이너로 컨텐츠 강조
// - 높은 대비율로 가독성 향상
```

#### 8.1.2 타이포그래피 (Inter Font Style - Figma)

```kotlin
val Typography = Typography(
    // Headings
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default, // Inter equivalent
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 41.6.sp,    // 1.3x
        letterSpacing = (-0.64).sp
    ),

    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),

    // Body Text
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.4.sp,    // 1.4x
        letterSpacing = 0.sp
    ),

    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.6.sp,    // 1.4x
        letterSpacing = (-0.14).sp
    ),

    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.8.sp,    // 1.4x
        letterSpacing = (-0.12).sp
    ),

    // Labels
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.6.sp,
        letterSpacing = 0.sp
    ),

    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    )
)

// 타이포그래피 원칙:
// - Inter 폰트 스타일 (Material 3 기본 폰트 사용)
// - 명확한 계층 구조 (Display > Headline > Body > Label)
// - 적절한 Line Height (1.3x~1.4x)로 가독성 향상
// - Negative Letter Spacing으로 모던한 느낌
```

### 8.2 화면별 UI 사양

#### 8.2.1 로그인/회원가입 (Figma Design)

```
┌─────────────────────────────────────┐
│    [Dark Navy Background #0D0D1B]   │
│                                     │
│                                     │
│         HIThere                     │  ← Display Large, Bold, #EEEEEE
│                                     │
│    "단국대 학생들의 즉석 만남"         │  ← Body Medium, #6C7278
│                                     │
│                                     │
│  ╔═════════════════════════════╗   │
│  ║   [White Card Container]    ║   │  ← Surface White, Rounded 24dp
│  ║                             ║   │
│  ║  ┌───────────────────────┐ ║   │
│  ║  │ 📧 이메일              │ ║   │  ← Icon: Primary500
│  ║  │ xxx@dankook.ac.kr     │ ║   │  ← Text: TextDark
│  ║  └───────────────────────┘ ║   │  ← Border: Rounded 12dp
│  ║                             ║   │
│  ║  ┌───────────────────────┐ ║   │
│  ║  │ 🔒 비밀번호            │ ║   │  ← Icon: Primary500
│  ║  │ ••••••••        👁    │ ║   │  ← Text: TextDark
│  ║  └───────────────────────┘ ║   │  ← Border: Rounded 12dp
│  ║                             ║   │
│  ║  ┌───────────────────────┐ ║   │
│  ║  │      로그인           │ ║   │  ← Primary500 Button
│  ║  └───────────────────────┘ ║   │  ← Height: 56dp, Rounded 12dp
│  ║                             ║   │
│  ╚═════════════════════════════╝   │
│                                     │
│    계정이 없으신가요? [회원가입]      │  ← Secondary: #6C7278
│                     └─Primary400    │
│                                     │
└─────────────────────────────────────┘

컬러 스킴:
- Background: #0D0D1B (Dark Navy)
- Card Container: #FFFFFF (White, 24dp rounded)
- Primary Button: #1D61E7 (Blue, 12dp rounded)
- Input Border (Focused): #1D61E7
- Input Border (Unfocused): #ACB5BB
- Icons: #1D61E7 (Primary500)
- Text on White: #1A1C1E (TextDark)
- Secondary Text: #6C7278
- Link Text: #4D81E7 (Primary400)

UX 요구사항:
- @dankook.ac.kr 도메인만 허용
- 실시간 유효성 검사
- 로딩 상태 표시 (CircularProgressIndicator)
- 에러 메시지 필드 하단 표시 (#DC3545)
- Card elevation: 8dp
- Input fields: 12dp rounded corners
- Button: 56dp height, 12dp rounded corners
```

#### 8.2.2 매칭 화면

```
┌─────────────────────────────────────┐
│  [☰]         HIThere        [👤]   │
├─────────────────────────────────────┤
│                                     │
│         [Animated Radar]            │
│                                     │
│      근처 활성 사용자: 8명            │
│                                     │
│  ┌─────────────────────────────┐   │
│  │    반경: 200m  [- 🎯 +]     │   │
│  │  100m   200m   300m   500m  │   │
│  │   ○      ●      ○      ○    │   │
│  └─────────────────────────────┘   │
│                                     │
│  ┌─────────────────────────────┐   │
│  │     🔍 매칭 시작하기          │   │
│  └─────────────────────────────┘   │
│                                     │
│  ┌─────────────────────────────┐   │
│  │     💬 내 채팅 목록           │   │
│  └─────────────────────────────┘   │
└─────────────────────────────────────┘

UX 요구사항:
- 레이더 애니메이션
- 반경 슬라이더 (100~500m)
- 근처 사용자 수 실시간 업데이트
- 매칭 중 로딩 애니메이션
```

#### 8.2.3 채팅 리스트

```
┌─────────────────────────────────────┐
│  [←]         채팅 목록              │
├─────────────────────────────────────┤
│  ┌───────────────────────────────┐ │
│  │ [👤] 익명456           2분 전   │ │
│  │      안녕하세요!              │ │
│  │                          [3]  │ │
│  └───────────────────────────────┘ │
│                                     │
│  ┌───────────────────────────────┐ │
│  │ [👤] 익명789          15분 전  │ │
│  │      반갑습니다~               │ │
│  └───────────────────────────────┘ │
└─────────────────────────────────────┘

UX 요구사항:
- Pull-to-refresh
- 읽지 않은 메시지 뱃지
- 최신 메시지 순 정렬
- 스와이프로 나가기/삭제
- 무한 스크롤
```

#### 8.2.4 채팅방

```
┌─────────────────────────────────────┐
│  [←]  익명456 [⋮]                   │
│      온라인 • ~100m                  │
├─────────────────────────────────────┤
│              2024.01.01             │
│                                     │
│  ┌─────────────────┐                │
│  │ 안녕하세요!      │    14:20      │
│  └─────────────────┘                │
│                                     │
│                  ┌─────────────────┐│
│       14:21      │ 반갑습니다!      ││
│                  └─────────────────┘│
│                                     │
│         익명456님이 입력 중...        │
│                                     │
├─────────────────────────────────────┤
│  [+] [메시지 입력...]         [전송] │
└─────────────────────────────────────┘

UX 요구사항:
- 말풍선 디자인
- 날짜 구분선
- 타이핑 인디케이터
- 읽음 표시 (✓✓)
- 자동 스크롤
- 이미지 첨부
```

### 8.3 상호작용

```yaml
Transitions:
  screen_transition: "슬라이드 (300ms)"
  modal_popup: "페이드 + 스케일 (200ms)"
  button_press: "스케일 다운 (100ms)"

Animations:
  loading: "Shimmer or circular progress"
  matching: "레이더 회전 (2초 주기)"
  new_message: "페이드인 + 슬라이드업"
  typing_indicator: "점 3개 순차 깜빡임"

Feedback:
  haptic: "중요 액션 시"
  sound: "새 메시지 수신음"
  visual: "리플 효과"
```

### 8.4 접근성

```yaml
Content Descriptions:
  - 모든 버튼 contentDescription
  - TalkBack 지원

Touch Targets:
  - 최소 48x48dp

Contrast Ratio:
  - 텍스트: 최소 4.5:1

Font Scaling:
  - sp 단위 사용

Color Blindness:
  - 색상 + 아이콘/텍스트 함께 사용
```

---

## 9. 구현 로드맵

### 9.1 개발 단계별 계획

```yaml
Phase 1: MVP (4주)
  Week 1-2: Backend 기반 구축
    - MongoDB 설정 및 스키마
    - Firebase Authentication
    - REST API 기본 엔드포인트
    - WebSocket 서버 기본 구조

  Week 3-4: Android 기본 기능
    - MVVM + Clean Architecture 구조
    - 로그인/회원가입
    - 위치 권한 및 업데이트
    - 기본 매칭 기능

Phase 2: Core Features (4주)
  Week 5-6: 채팅 기능
    - WebSocket 실시간 통신
    - 채팅방 리스트 (Paging 3)
    - 메시지 송수신
    - Room Database 캐싱

  Week 7-8: 고급 기능
    - 매칭 알고리즘 최적화
    - 타이핑 인디케이터
    - 이미지 전송
    - FCM 푸시 알림

Phase 3: 품질 개선 (2주)
  Week 9-10: Testing & Optimization
    - 단위/통합 테스트
    - UI/UX 개선
    - 성능 최적화
    - 보안 검토

Phase 4: Launch (2주)
  Week 11-12: 배포 준비
    - 신고/차단 시스템
    - 관리자 대시보드
    - 베타 테스트
    - 스토어 등록
```

### 9.2 기술적 고려사항

#### 성능 최적화

```yaml
Backend:
  - Database indexing (2dsphere, compound)
  - MongoDB Aggregation Pipeline 활용
  - Application-level in-memory caching
  - Connection pool 최적화
  - Load balancing
  - WebSocket connection pooling

Android:
  - Image caching (Coil)
  - Request batching
  - Response compression
  - RecyclerView optimization
  - WebSocket 재사용
```

#### 모니터링

```yaml
Backend:
  - APM (Datadog/New Relic)
  - ELK Stack
  - Metrics (latency, error rate)

Mobile:
  - Firebase Crashlytics
  - Firebase Analytics
  - Performance Monitoring
```

---

## 10. 예상 비용 및 리소스

```yaml
Infrastructure (월간):
  database: "$50-100 (MongoDB Atlas)"
  cache: "$20-40 (Redis Cloud)"
  storage: "$10-20 (S3/Firebase)"
  compute: "$100-200 (EC2/Cloud Run)"
  cdn: "$10-20"
  monitoring: "$20-50"
  total: "$210-430/month"

Development Team:
  backend_developer: 1명 (2-3개월)
  android_developer: 1명 (2-3개월)
  designer: 1명 (파트타임, 1개월)
  pm: 1명 (파트타임, 3개월)

Third-party:
  firebase: "무료 플랜"
  maps_api: "$200 크레딧"
  fcm: "무료"
```

---

## 11. 위험 요소 및 대응

```yaml
Technical Risks:
  - 위치 정보 부정확 → 실내 보정, WiFi 활용
  - WebSocket 불안정 → 자동 재연결, REST fallback
  - DB 확장성 → Sharding, 읽기 복제본

Business Risks:
  - 악용/부적절 사용 → 신고 시스템, AI 필터링
  - 초기 사용자 부족 → 오프라인 마케팅

Legal Risks:
  - 개인정보 유출 → 암호화, 보안 감사
```

---

## 12. 성공 지표 (KPI)

```yaml
User Metrics:
  dau: "> 200명"
  retention:
    day_1: "> 40%"
    day_7: "> 20%"
    day_30: "> 10%"

Match Metrics:
  success_rate: "> 60%"
  avg_match_time: "< 3분"
  matches_per_day: "> 1.5"

Engagement:
  messages_per_match: "> 10"
  session_duration: "> 5분"
  response_rate: "> 70% (24h)"

Technical:
  api_latency_p95: "< 500ms"
  websocket_uptime: "> 99.5%"
  crash_free_rate: "> 99%"
  app_load_time: "< 2s"
```

---

## 요약

### 핵심 개선사항

1. **매칭 반경**: 50m → 100-500m 가변
2. **데이터베이스**: MongoDB + Geospatial Queries
3. **보안**: Firebase Auth + JWT + 위치 난독화
4. **아키텍처**: MVVM + Clean Architecture
5. **실시간 통신**: WebSocket + REST 하이브리드

### 다음 단계

1. Phase 1 MVP 개발 시작
2. 단국대 학생 베타 테스트
3. 피드백 수집 및 개선
4. 정식 출시

---

**문서 버전**: 1.0
**최종 수정일**: 2025-01-19
**작성자**: HIThere Development Team