package com.moviebooking.movie_booking_backend.entity;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "booking_seats",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_active_show_seat",
                columnNames = {"show_id","seat_id","active"}))
@Getter
@Setter
@NoArgsConstructor
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name ="show_id")
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "seat_id")
    private Seat seat;


    @Column(nullable = false,precision = 10,scale = 2)
    private BigDecimal price;

    @Column(name="active")
    private Boolean active = true;

}
