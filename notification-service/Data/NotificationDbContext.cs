using GymNotification.Model;
using Microsoft.EntityFrameworkCore;

namespace GymNotification.Data;

public class NotificationDbContext : DbContext
{
    public NotificationDbContext(DbContextOptions<NotificationDbContext> options) : base(options)
    {
    }

    public DbSet<Notification> Notifications => Set<Notification>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.Entity<Notification>(entity =>
        {
            entity.ToTable("notifications");
            entity.Property(n => n.CreatedAt).HasColumnType("timestamp without time zone");
            entity.HasIndex(n => n.MemberId);
        });
    }
}
