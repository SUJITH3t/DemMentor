import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:provider/provider.dart';
import 'package:stomp_dart_client/stomp_dart_client.dart';
import '../config/app_config.dart';
import '../providers/auth_provider.dart';

class ChatScreen extends StatefulWidget {
  const ChatScreen({super.key});

  @override
  State<ChatScreen> createState() => _ChatScreenState();
}

class _ChatScreenState extends State<ChatScreen> {
  Map<String, dynamic>? conversation;
  List<dynamic> messages = [];
  bool loading = true;
  String? error;
  StompClient? stompClient;

  final _msgCtrl = TextEditingController();
  final _picker = ImagePicker();

  @override
  void initState() {
    super.initState();
    _initChat();
  }

  @override
  void dispose() {
    stompClient?.deactivate();
    _msgCtrl.dispose();
    super.dispose();
  }

  Future<void> _initChat() async {
    final auth = context.read<AuthProvider>();
    if (auth.connectedClinics.isEmpty) {
      setState(() {
        loading = false;
        error = 'Connect to a dental clinic first to chat with your doctor.';
      });
      return;
    }

    try {
      final orgId = auth.connectedClinics[0]['organizationId'];
      final conv = await auth.api.post('/patient/chat/start/$orgId');
      final msgs = await auth.api.get('/chat/conversations/${conv['id']}/messages');
      if (mounted) {
        setState(() {
          conversation = conv;
          messages = msgs as List<dynamic>;
          loading = false;
        });
      }
      await _connectWebSocket(conv['id']);
    } catch (e) {
      if (mounted) {
        setState(() {
          error = e.toString();
          loading = false;
        });
      }
    }
  }

  Future<void> _connectWebSocket(String convId) async {
    final token = await context.read<AuthProvider>().api.getAccessToken();
    stompClient = StompClient(
      config: StompConfig(
        url: AppConfig.wsUrl,
        stompConnectHeaders: {if (token != null) 'Authorization': 'Bearer $token'},
        onConnect: (frame) {
          stompClient?.subscribe(
            destination: '/topic/chat/$convId',
            callback: (stompFrame) {
              if (stompFrame.body != null && mounted) {
                final incoming = jsonDecode(stompFrame.body!);
                setState(() {
                  if (!messages.any((m) => m['id'] == incoming['id'])) {
                    messages.add(incoming);
                  }
                });
              }
            },
          );
        },
      ),
    );
    stompClient?.activate();
  }

  Future<void> _sendText() async {
    if (conversation == null || _msgCtrl.text.trim().isEmpty) return;
    final text = _msgCtrl.text.trim();
    _msgCtrl.clear();
    try {
      final created = await context.read<AuthProvider>().api.post('/chat/messages', {
        'conversationId': conversation!['id'],
        'content': text,
      });
      if (mounted) {
        setState(() {
          if (!messages.any((m) => m['id'] == created['id'])) {
            messages.add(created);
          }
        });
      }
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
    }
  }

  Future<void> _sendImage() async {
    if (conversation == null) return;
    final picked = await _picker.pickImage(source: ImageSource.gallery, imageQuality: 80);
    if (picked == null) return;
    try {
      final created = await context.read<AuthProvider>().api.uploadMultipart(
            '/chat/conversations/${conversation!['id']}/image',
            picked.path,
            caption: 'Shared photo',
          );
      if (mounted) {
        setState(() {
          if (!messages.any((m) => m['id'] == created['id'])) {
            messages.add(created);
          }
        });
      }
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
    }
  }

  @override
  Widget build(BuildContext context) {
    final userId = context.watch<AuthProvider>().user?['id'];
    return Scaffold(
      appBar: AppBar(
        title: Text(conversation != null ? 'Dr. ${conversation!['doctorName']}' : 'Chat with Doctor'),
      ),
      body: loading
          ? const Center(child: CircularProgressIndicator())
          : error != null
              ? Center(child: Padding(padding: const EdgeInsets.all(24), child: Text(error!)))
              : Column(
                  children: [
                    Expanded(
                      child: ListView.builder(
                        padding: const EdgeInsets.all(16),
                        itemCount: messages.length,
                        itemBuilder: (context, idx) {
                          final m = messages[idx];
                          final isMine = m['senderUserId'] == userId;
                          return Align(
                            alignment: isMine ? Alignment.centerRight : Alignment.centerLeft,
                            child: Container(
                              margin: const EdgeInsets.only(bottom: 8),
                              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                              decoration: BoxDecoration(
                                color: isMine ? const Color(0xFF0D9488) : Colors.grey.shade200,
                                borderRadius: BorderRadius.circular(14),
                              ),
                              child: Text(
                                m['content'] ?? '',
                                style: TextStyle(color: isMine ? Colors.white : Colors.black87),
                              ),
                            ),
                          );
                        },
                      ),
                    ),
                    Padding(
                      padding: const EdgeInsets.all(12),
                      child: Row(
                        children: [
                          IconButton(icon: const Icon(Icons.image_outlined), onPressed: _sendImage),
                          Expanded(
                            child: TextField(
                              controller: _msgCtrl,
                              decoration: const InputDecoration(
                                hintText: 'Message your doctor...',
                                border: OutlineInputBorder(),
                                isDense: true,
                              ),
                            ),
                          ),
                          const SizedBox(width: 8),
                          IconButton.filled(
                            onPressed: _sendText,
                            icon: const Icon(Icons.send),
                            style: IconButton.styleFrom(backgroundColor: const Color(0xFF0D9488)),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
    );
  }
}
