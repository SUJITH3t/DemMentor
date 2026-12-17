import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../providers/auth_provider.dart';

class NotificationsScreen extends StatefulWidget {
  const NotificationsScreen({super.key});

  @override
  State<NotificationsScreen> createState() => _NotificationsScreenState();
}

class _NotificationsScreenState extends State<NotificationsScreen> {
  List<dynamic> notifications = [];
  bool loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => loading = true);
    try {
      final res = await context.read<AuthProvider>().api.get('/notifications');
      if (mounted) setState(() => notifications = res as List<dynamic>);
    } catch (_) {}
    if (mounted) setState(() => loading = false);
  }

  Future<void> _markRead(String id) async {
    await context.read<AuthProvider>().api.patch('/notifications/$id/read');
    await _load();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Notifications')),
      body: loading
          ? const Center(child: CircularProgressIndicator())
          : notifications.isEmpty
              ? const Center(child: Text('No notifications yet.'))
              : ListView.builder(
                  itemCount: notifications.length,
                  itemBuilder: (context, idx) {
                    final n = notifications[idx];
                    return ListTile(
                      leading: Icon(
                        n['read'] == true ? Icons.notifications_none : Icons.notifications_active,
                        color: n['read'] == true ? Colors.grey : const Color(0xFF0D9488),
                      ),
                      title: Text(n['title'], style: const TextStyle(fontWeight: FontWeight.bold)),
                      subtitle: Text(n['body']),
                      onTap: () => _markRead(n['id']),
                    );
                  },
                ),
    );
  }
}
